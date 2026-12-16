"""Focused, dependency-free schema contract drift checks, not a general schema validator."""
import json
import re
from pathlib import Path

root = Path(__file__).resolve().parents[2]
schema = json.loads((root / "authoring/adventure-v1.schema.json").read_text(encoding="utf-8"))
defs = schema["$defs"]
runtime = root / "android/core/src/main/kotlin/com/playereden/edensatchel/core"
parser = (runtime / "AdventureImport.kt").read_text(encoding="utf-8")
model = (runtime / "AdventureModel.kt").read_text(encoding="utf-8")
repair = (root / "authoring/REPAIR.md").read_text(encoding="utf-8")

def require(condition, message):
    if not condition:
        raise SystemExit("Authoring contract drift: " + message)

objects = [schema, defs["item"], defs["scene"], defs["choice"]]
objects += defs["condition"]["oneOf"] + defs["effect"]["oneOf"]
expected_fields = [set(o["required"]) for o in objects]
runtime_fields = [
    set(re.findall(r'"([^"]+)"', fields))
    for fields in re.findall(r'Obj\([^,\n]+,[^,\n]+,setOf\(([^)]+)\)\)', parser)
]
require(sorted(map(sorted, expected_fields)) == sorted(map(sorted, runtime_fields)), "required object fields")
for o in objects:
    require(o["additionalProperties"] is False and set(o["properties"]) == set(o["required"]), "closed object")
operations = {o["properties"]["type"]["const"] for o in objects if "type" in o["properties"]}
runtime_ops = set(re.findall(r'"([^"]+)" -> Obj\(', parser))
require(operations == runtime_ops == {"hasItem", "flagEquals", "adjustItem", "setFlag"}, "operation variants")
for obj, field, limit in [(schema, "items", 64), (schema, "flags", 64), (schema, "scenes", 128),
                          (defs["scene"], "choices", 12), (defs["choice"], "conditions", 8),
                          (defs["choice"], "effects", 8)]:
    require(obj["properties"][field]["maxItems"] == limit and f'list("{field}",{limit}' in parser, field + " limit")
require(schema["properties"]["format"]["const"] == 1 and "input.format!=1" in model, "format version")
require(schema["properties"]["revision"]["minimum"] == 1 and schema["properties"]["revision"]["maximum"] == 2147483647 and "input.revision<=0" in model, "revision bounds")
require(schema["properties"]["scenes"]["minItems"] == 1 and "input.scenes.size !in 1..128" in model, "scene minimum")
for obj, field, maximum in [(schema, "title", 120), (defs["item"], "title", 120), (defs["scene"], "title", 120),
                            (defs["scene"], "narrative", 8000), (defs["choice"], "label", 160)]:
    require(obj["properties"][field]["maxLength"] == maximum and obj["properties"][field]["minLength"] == 1, field + " text bounds")
require(defs["condition"]["oneOf"][0]["properties"]["minimum"] == {"type":"integer","minimum":1,"maximum":9999}, "inventory minimum")
require(defs["effect"]["oneOf"][0]["properties"]["delta"] == {"type":"integer","minimum":-9999,"maximum":9999,"not":{"const":0}}, "inventory delta")
require("c.minimum !in 1..9999" in model and "e.delta==0||e.delta !in -9999..9999" in model, "runtime inventory bounds")
codes = set(re.findall(r'"([EW]_[A-Z_]+)"', parser + model))
documented = set(re.findall(r'\b[EW]_[A-Z_]+\b', repair))
require(codes == documented, "repair diagnostic coverage: " + repr(sorted(codes ^ documented)))

def validate_subset(value, rule):
    """Only keywords used by this checked-in schema; not a generic JSON Schema engine."""
    if "$ref" in rule:
        return validate_subset(value, defs[rule["$ref"].split("/")[-1]])
    if "oneOf" in rule:
        return sum(validate_subset(value, r) for r in rule["oneOf"]) == 1
    if "const" in rule and (type(value) != type(rule["const"]) or value != rule["const"]):
        return False
    if "not" in rule and validate_subset(value, rule["not"]):
        return False
    kind = rule.get("type")
    if kind and type(value) != {"object": dict, "array": list, "string": str, "integer": int, "boolean": bool}[kind]:
        return False
    if isinstance(value, dict):
        props = rule.get("properties", {})
        if not set(rule.get("required", [])) <= value.keys():
            return False
        if rule.get("additionalProperties") is False and not value.keys() <= props.keys():
            return False
        if not all(validate_subset(value[k], r) for k, r in props.items() if k in value):
            return False
    if isinstance(value, list):
        if not rule.get("minItems", 0) <= len(value) <= rule.get("maxItems", 10**9):
            return False
        if rule.get("uniqueItems") and len({json.dumps(v, sort_keys=True) for v in value}) != len(value):
            return False
        if "items" in rule and not all(validate_subset(v, rule["items"]) for v in value):
            return False
    if isinstance(value, str):
        if not rule.get("minLength", 0) <= len(value) <= rule.get("maxLength", 10**9):
            return False
        if "pattern" in rule and not re.search(rule["pattern"], value):
            return False
    if type(value) is int and not rule.get("minimum", -10**20) <= value <= rule.get("maximum", 10**20):
        return False
    for sub in rule.get("allOf", []):
        if not validate_subset(value, sub):
            return False
    if "if" in rule:
        branch = "then" if validate_subset(value, rule["if"]) else "else"
        if branch in rule and not validate_subset(value, rule[branch]):
            return False
    return True

for name in ("lost-coin", "bridge-bell"):
    example = json.loads((root / "examples/adventures" / (name + ".json")).read_text(encoding="utf-8"))
    require(validate_subset(example, schema), name + " structural schema")
    invalid = dict(example, unsupported=True)
    require(not validate_subset(invalid, schema), "unknown field rejection")
    invalid = dict(example, revision=0)
    require(not validate_subset(invalid, schema), "revision rejection")
print("AUTHORING_CONTRACT PASS: structural fields, operation variants, bounds, diagnostics and two examples")
