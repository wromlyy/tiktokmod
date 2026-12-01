"""Let pytest run from any directory: the tests import the `tiktokmi` package
from the repository root and each other from tests/ (unittest discover does the
same by starting in the root)."""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
for path in (HERE, os.path.join(HERE, "tests")):
    if path not in sys.path:
        sys.path.insert(0, path)
