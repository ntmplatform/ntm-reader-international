#!/usr/bin/env python3
"""Checks a translated strings.xml against values/strings.xml: valid XML, same keys, same placeholders, plural forms.
Usage: python3 tools/check_translation.py app/src/main/res/values-de/strings.xml [...]"""
import re, sys, xml.etree.ElementTree as ET

BASE = "app/src/main/res/values/strings.xml"
PLURALS = {  # CLDR plural categories needed per language (Android quantity names)
    "ar": {"zero", "one", "two", "few", "many", "other"}, "pl": {"one", "few", "many", "other"},
    "ru": {"one", "few", "many", "other"}, "uk": {"one", "few", "many", "other"}, "be": {"one", "few", "many", "other"},
    "cs": {"one", "few", "many", "other"}, "sk": {"one", "few", "many", "other"}, "lt": {"one", "few", "many", "other"},
    "sl": {"one", "two", "few", "other"}, "hr": {"one", "few", "other"}, "bs": {"one", "few", "other"},
    "sr": {"one", "few", "other"}, "cnr": {"one", "few", "other"}, "ro": {"one", "few", "other"}, "lv": {"zero", "one", "other"},
    "ga": {"one", "two", "few", "many", "other"}, "mt": {"one", "two", "few", "many", "other"},
    "zh": {"other"}, "id": {"other"}, "in": {"other"},
}

def load(path):
    root = ET.parse(path).getroot()
    strings = {e.get("name"): (e.text or "") for e in root.findall("string") if e.get("translatable") != "false"}
    plurals = {e.get("name"): {i.get("quantity"): (i.text or "") for i in e.findall("item")} for e in root.findall("plurals")}
    return strings, plurals

def holders(text):
    return sorted(set(re.findall(r"%\d\$[sd]|%%|\{[a-zA-Z]+\}", text)))

def language(path):
    folder = path.split("/")[-2].replace("values-", "")
    return folder.split("+")[1] if folder.startswith("b+") else folder.split("-")[0]

def main(paths):
    base_strings, base_plurals = load(BASE)
    ok = True
    for path in paths:
        try:
            strings, plurals = load(path)
        except ET.ParseError as e:
            print(f"{path}: XML ERROR {e}"); ok = False; continue
        raw = open(path, encoding="utf-8").read()
        for bad in re.findall(r"[^\\]'", re.sub(r"<!--.*?-->", "", raw))[:3]:
            print(f"{path}: unescaped apostrophe near {bad!r}"); ok = False
        missing = set(base_strings) - set(strings); extra = set(strings) - set(base_strings)
        if missing: print(f"{path}: missing {sorted(missing)[:20]} ({len(missing)})"); ok = False
        if extra: print(f"{path}: extra {sorted(extra)[:20]}"); ok = False
        for key, value in strings.items():
            if key in base_strings and holders(value) != holders(base_strings[key]):
                print(f"{path}: placeholders differ in {key}: {holders(value)} vs {holders(base_strings[key])}"); ok = False
        need = PLURALS.get(language(path), {"one", "other"})
        for key in base_plurals:
            forms = plurals.get(key)
            if not forms: print(f"{path}: missing plurals {key}"); ok = False; continue
            if not need.issubset(forms): print(f"{path}: plurals {key} lacks {sorted(need - set(forms))}"); ok = False
            for q, v in forms.items():
                if holders(v) != holders(base_plurals[key]["other"]):
                    print(f"{path}: plural {key}/{q} placeholders {holders(v)}"); ok = False
        if ok: print(f"{path}: OK ({len(strings)} strings)")
    return ok

if __name__ == "__main__":
    sys.exit(0 if main(sys.argv[1:]) else 1)
