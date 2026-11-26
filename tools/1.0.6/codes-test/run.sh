#!/bin/sh
# Re-run the share code tests (needs the compiled classes in ../out).
cd "$(dirname "$0")"
javac -proc:none -d bin -cp "/tmp/cz/cp/gson-2.13.2.jar" CodesTest.java && \
java -cp "bin:/tmp/cz/cp/gson-2.13.2.jar" CodesTest 1532 de2848b9 e6163d8d
