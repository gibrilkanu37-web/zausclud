"""Prints the middle of the button with the given text on the virtual phone's screen."""
import re
import sys

screen = open("shots/u.xml", encoding="utf-8", errors="replace").read()
found = re.search(r'text="' + re.escape(sys.argv[1]) + r'"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', screen)
if found:
    x1, y1, x2, y2 = map(int, found.groups())
    print((x1 + x2) // 2, (y1 + y2) // 2)
