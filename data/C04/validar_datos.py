"""Compruebo exclusivamente los ficheros C04; no implemento el importador A10."""
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parent

def load(name):
    return json.loads((ROOT / name).read_text(encoding="utf-8-sig"))

def severity(score):
    return "NINGUNA" if score == 0 else "BAJA" if score < 4 else "MEDIA" if score < 7 else "ALTA" if score < 9 else "CRITICA"

def base_score(vector):
    # Compruebo los ejemplos Base 3.1 S:U con la ecuación de FIRST.
    # Limito esta utilidad a los vectores del lote; A08 sigue siendo del backend.
    prefix, *parts = vector.split("/")
    assert prefix == "CVSS:3.1"
    m = dict(p.split(":") for p in parts)
    assert set(m) == {"AV", "AC", "PR", "UI", "S", "C", "I", "A"}
    assert m["S"] == "U", "Este comprobador de fixtures solo cubre S:U"
    impact = {"N": 0, "L": .22, "H": .56}
    iss = 1 - math.prod(1-impact[m[k]] for k in ("C", "I", "A"))
    if iss == 0:
        return 0.0
    exploit = 8.22 * {"N":.85,"A":.62,"L":.55,"P":.2}[m["AV"]] * {"L":.77,"H":.44}[m["AC"]] * {"N":.85,"L":.62,"H":.27}[m["PR"]] * {"N":.85,"R":.62}[m["UI"]]
    return math.ceil(round(min(6.42*iss+exploit,10),5)*10)/10

def check_records(rows, asset_names):
    errors = []
    seen = set()
    required={"identifier","title","assetNames","cvssVersion","vector","baseScore","severity","status"}
    for index, row in enumerate(rows, 1):
        def error(field):
            errors.append({"record":index,"field":field})
        assert required <= row.keys(), (index,"campos obligatorios")
        assert row["identifier"] not in seen, "Identificador repetido"
        seen.add(row["identifier"])
        assert row["title"] and len(row["title"]) <= 200
        assert row["status"] in {"ABIERTA","PENDIENTE_REMEDIACION","RESUELTA","CERRADA"}
        assert row["cvssVersion"] == "3.1"
        score=row["baseScore"]
        if not 0 <= score <= 10 or score != base_score(row["vector"]):
            error("baseScore")
        # Evito un error secundario de severidad para una puntuación ya fuera de rango.
        if 0 <= score <= 10 and row["severity"] != severity(score):
            error("severity")
        if not row["assetNames"] or not set(row["assetNames"]) <= asset_names:
            error("assetNames")
    return errors

def main():
    providers=load("proveedores.json")
    assets=load("activos.json")
    assert len({p["name"] for p in providers}) == len(providers)
    assert len({a["name"] for a in assets}) == len(assets)
    for p in providers:
        assert p["criticality"] in {"ALTA","MEDIA","BAJA"}
        assert {"name","service","criticality","nextReviewDate"} <= p.keys()
    for a in assets:
        assert a["providerName"] in {p["name"] for p in providers}
        assert a["type"] in {"API","SERVIDOR","BASE_DATOS","APLICACION_WEB","OTRO"}
        assert a["environment"] in {"PROD","PRE","DEV"}
    good=load("vulnerabilidades-validas.json")
    assert len(good) == 25
    assert {r["severity"] for r in good} == {"NINGUNA","BAJA","MEDIA","ALTA","CRITICA"}
    assert any(len(r["assetNames"])>1 for r in good), "Falta cobertura N:M"
    assert not check_records(good,{a["name"] for a in assets})
    actual=check_records(load("vulnerabilidades-con-errores.json"),{a["name"] for a in assets})
    expected=[{k:e[k] for k in ("record","field")} for e in load("errores-esperados.json")]
    assert actual == expected, (actual,expected)
    print(json.dumps({"providers":len(providers),"assets":len(assets),"validRecords":25,"validErrors":0,"negativeFixtureErrors":actual,"result":"PASS","backendImportTest":"PENDING_A10"},ensure_ascii=False,indent=2))

if __name__ == "__main__":
    main()
