#!/usr/bin/env python3
"""Developer-only catalog generator. Not part of the plugin's runtime.
Requires Python 3 and a JDK. Upstream code is pinned, and its BSD-2
license notices are written next to the generated data.
"""
import argparse
import pathlib
import re
import subprocess
import tempfile
import urllib.request

REF = "runelite-parent-1.13.10"
BASE = f"https://raw.githubusercontent.com/runelite/runelite/{REF}/"
FARM = "runelite-client/src/main/java/net/runelite/client/plugins/timetracking/farming/"
API = "runelite-api/src/main/java/net/runelite/api/gameval/ItemID.java"
ROOT = pathlib.Path(__file__).resolve().parents[1]
OUT = ROOT / "src/main/resources"

def read(name, path, source_dir):
    if source_dir:
        return (source_dir / name).read_text(encoding="utf-8")
    with urllib.request.urlopen(BASE + path, timeout=30) as response:
        return response.read().decode("utf-8")

def strip(source):
    return re.sub(r"(?m)^(package |import |@RequiredArgsConstructor|@Getter|\s*@Nullable).*\n", "", source)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source-dir", type=pathlib.Path)
    args = parser.parse_args()
    original = {name: read(name, FARM + name, args.source_dir)
                for name in ("Produce.java", "PatchImplementation.java", "PatchState.java")}
    original["ItemID.java"] = read("ItemID.java", API, args.source_dir)
    item_ids = dict(re.findall(r"(?m)^\tpublic static final int (\w+) = (\d+);", original["ItemID.java"]))
    produce = strip(original["Produce.java"])
    produce = re.sub(r"ItemID\.(\w+)", lambda m: item_ids[m.group(1)], produce)
    produce = produce.replace("private final String name;",
        """private final String name;
    public String getName() { return name; }
    public int getContractVarbitValue() { return contractVarbitValue; }
    public PatchImplementation getPatchImplementation() { return patchImplementation; }
    public int getItemID() { return itemID; }
    public int getTickrate() { return tickrate; }
    public int getStages() { return stages; }
    public int getRegrowTickrate() { return regrowTickrate; }
    public int getHarvestStages() { return harvestStages; }
    Produce(String name, int contractVarbitValue, PatchImplementation patchImplementation,
            int itemID, int tickrate, int stages, int regrowTickrate, int harvestStages) {
        this.name = name;
        this.contractVarbitValue = contractVarbitValue;
        this.patchImplementation = patchImplementation;
        this.itemID = itemID;
        this.tickrate = tickrate;
        this.stages = stages;
        this.regrowTickrate = regrowTickrate;
        this.harvestStages = harvestStages;
    }""")
    patch = strip(original["PatchImplementation.java"])
    patch = patch.replace("private final Tab tab;", """private final Tab tab;
    PatchImplementation(Tab tab, String name, boolean healthCheckRequired) {
        this.tab = tab;
        this.name = name;
        this.healthCheckRequired = healthCheckRequired;
    }
    boolean isHealthCheckRequired() { return healthCheckRequired; }""")
    tabs = sorted(set(re.findall(r"Tab\.(\w+)", patch)))
    state = strip(original["PatchState.java"]).replace("@Value\n", "")
    state = state.replace("private final int stage;", """private final int stage;
    PatchState(Produce produce, CropState cropState, int stage) {
        this.produce = produce;
        this.cropState = cropState;
        this.stage = stage;
    }
    Produce getProduce() { return produce; }
    CropState getCropState() { return cropState; }
    int getStage() { return stage; }""")
    export = """public class Export {
    public static void main(String[] args) {
        System.out.println("# RuneLite 1.13.10; patch, value, item, contract, name, state, stage, stages, tickMinutes, healthCheck");
        for (PatchImplementation patch : PatchImplementation.values()) {
            switch (patch) {
                case HERB: case TREE: case FRUIT_TREE: case HARDWOOD_TREE: case SEAWEED:
                case CACTUS: case CALQUAT: case CRYSTAL_TREE: case CELASTRUS: case REDWOOD:
                case HOPS: case FLOWER: case ALLOTMENT: case BUSH: case MUSHROOM: case BELLADONNA: break;
                default: continue;
            }
            for (int value = 0; value < 256; value++) {
                PatchState s = patch.forVarbitValue(value);
                if (s == null || (s.getProduce().getContractVarbitValue() <= 0
                    && (s.getProduce().getPatchImplementation() != patch || s.getProduce() == Produce.ANYHERB
                        || s.getProduce() == Produce.GOUTWEED))) continue;
                Produce p = s.getProduce();
                System.out.printf("%s\\t%d\\t%d\\t%d\\t%s\\t%s\\t%d\\t%d\\t%d\\t%b%n",
                    patch.name(), value, p.getItemID(), p.getContractVarbitValue(),
                    p.getName(), s.getCropState().name(), s.getStage(), s.getStages(),
                    s.getTickRate(), patch.isHealthCheckRequired());
            }
        }
    }
}"""
    with tempfile.TemporaryDirectory() as tmp:
        tmp = pathlib.Path(tmp)
        sources = {
            "Produce.java": produce, "PatchImplementation.java": patch, "PatchState.java": state,
            "Tab.java": "enum Tab {" + ",".join(tabs) + "}",
            "CropState.java": "enum CropState {HARVESTABLE,GROWING,DISEASED,DEAD,EMPTY,FILLING}",
            "Export.java": export,
        }
        for name, content in sources.items():
            (tmp / name).write_text(content, encoding="utf-8")
        subprocess.run(["javac", "--release", "11", *sources], cwd=tmp, check=True, timeout=45)
        data = subprocess.run(["java", "Export"], cwd=tmp, check=True, timeout=20,
                              stdout=subprocess.PIPE, text=True).stdout
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "contract-catalog.tsv").write_text(data, encoding="utf-8")
    notices = ["Catalog derived from RuneLite " + REF + ".\n" + BASE]
    for name in ("Produce.java", "PatchImplementation.java", "PatchState.java"):
        notices.append(name + "\n" + original[name].split("package ")[0].strip())
    notice = "\n\n".join(notices) + "\n"
    (ROOT / "THIRD-PARTY-NOTICES.txt").write_text(notice, encoding="utf-8")
    packaged = OUT / "META-INF" / "skilling-notifier"
    packaged.mkdir(parents=True, exist_ok=True)
    (packaged / "THIRD-PARTY-NOTICES.txt").write_text(notice, encoding="utf-8")
    print(f"Generated {len(data.splitlines()) - 1} state rows")

if __name__ == "__main__":
    main()
