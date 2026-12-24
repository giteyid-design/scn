import re
import subprocess
import xml.etree.ElementTree as ET

def adb(*args):
    result = subprocess.run(["adb", *args], capture_output=True, text=True, check=True)
    print(result.stdout, flush=True)
    return result.stdout

adb("shell", "uiautomator", "dump", "/sdcard/home.xml")
xml = adb("shell", "cat", "/sdcard/home.xml")
for node in ET.fromstring(xml).iter("node"):
    label = node.get("text", "") + " " + node.get("content-desc", "")
    if "Scan barcode" in label and node.get("enabled") == "true":
        coords = list(map(int, re.findall(r"\d+", node.get("bounds", ""))))
        if len(coords) == 4:
            adb("shell", "input", "tap", str((coords[0] + coords[2]) // 2), str((coords[1] + coords[3]) // 2))
            break
else:
    adb("logcat", "-d", "-s", "AndroidRuntime", "chromium")
    raise RuntimeError("Enabled Scan barcode button not present")
