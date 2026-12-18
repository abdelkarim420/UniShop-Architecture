"""Construit le WAR avec le cache Maven local. Aucun secret n'est écrit dans les sources."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument('--db-properties-from-war', type=Path)
parser.add_argument('--test-db', action='store_true')
args = parser.parse_args()
repo = Path(os.environ.get('M2_REPO', str(Path.home() / '.m2/repository')))
artifacts = [
    'jakarta/servlet/jakarta.servlet-api/6.0.0/jakarta.servlet-api-6.0.0.jar',
    'com/fasterxml/jackson/core/jackson-annotations/2.18.1/jackson-annotations-2.18.1.jar',
    'com/fasterxml/jackson/core/jackson-core/2.18.1/jackson-core-2.18.1.jar',
    'com/fasterxml/jackson/core/jackson-databind/2.18.1/jackson-databind-2.18.1.jar',
    'jakarta/servlet/jsp/jstl/jakarta.servlet.jsp.jstl-api/3.0.0/jakarta.servlet.jsp.jstl-api-3.0.0.jar',
    'org/glassfish/web/jakarta.servlet.jsp.jstl/3.0.1/jakarta.servlet.jsp.jstl-3.0.1.jar',
    'com/mysql/mysql-connector-j/9.4.0/mysql-connector-j-9.4.0.jar',
]
if args.test_db:
    artifacts.append('com/h2database/h2/2.2.224/h2-2.2.224.jar')
jars = [repo / a for a in artifacts]
missing = [str(p) for p in jars if not p.is_file()]
if missing:
    raise SystemExit('Dépendances absentes du cache Maven : ' + ', '.join(missing))
build = ROOT / 'target-local'
classes = build / 'classes'
classes.mkdir(parents=True, exist_ok=True)
sources = list((ROOT / 'src/main/java').rglob('*.java'))
javac = shutil.which('javac')
if not javac:
    raise SystemExit('JDK 17 requis : javac est introuvable.')
subprocess.run([javac, '--release', '17', '-encoding', 'UTF-8', '-cp', os.pathsep.join(map(str, jars)),
                '-d', str(classes), *map(str, sources)], check=True)
output = build / ('UniShop-rest-test.war' if args.test_db else 'UniShop-rest.war')
with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as war:
    web = ROOT / 'src/main/webapp'
    for p in web.rglob('*'):
        if p.is_file(): war.write(p, p.relative_to(web).as_posix())
    for p in classes.rglob('*.class'):
        war.write(p, 'WEB-INF/classes/' + p.relative_to(classes).as_posix())
    for p in jars[1:]: war.write(p, 'WEB-INF/lib/' + p.name)
    if args.test_db:
        war.writestr('WEB-INF/classes/db.properties', "db.driver=org.h2.Driver\ndb.url=jdbc:h2:mem:unishop_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=RUNSCRIPT FROM 'classpath:unishop-test.sql'\ndb.user=sa\ndb.password=\n")
        war.write(ROOT / 'tests/unishop-test.sql', 'WEB-INF/classes/unishop-test.sql')
    elif args.db_properties_from_war:
        with zipfile.ZipFile(args.db_properties_from_war) as source:
            war.writestr('WEB-INF/classes/db.properties', source.read('WEB-INF/classes/db.properties'))
    else:
        war.write(ROOT / 'src/main/resources/db.properties', 'WEB-INF/classes/db.properties')
print(output)
