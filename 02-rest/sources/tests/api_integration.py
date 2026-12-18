"""Tests HTTP sur la base H2 isolée du WAR de test. Exécuter sur une instance fraîche."""
import json
import sys
from urllib.error import HTTPError
from urllib.request import Request, urlopen

base = (sys.argv[1] if len(sys.argv) > 1 else 'http://localhost:8080/UniShop-rest-test').rstrip('/')

def appel(path, attendu, corps=None, type_contenu='application/json'):
    data = None if corps is None else (corps if isinstance(corps, bytes) else json.dumps(corps).encode())
    req = Request(base + path, data=data, headers={'Content-Type': type_contenu} if data is not None else {})
    try:
        with urlopen(req, timeout=20) as response:
            statut, contenu = response.status, response.read()
    except HTTPError as e:
        statut, contenu = e.code, e.read()
    assert statut == attendu, f'{path}: attendu {attendu}, reçu {statut}: {contenu[:300]!r}'
    print(f'OK {statut} {path}')
    return json.loads(contenu)

produits = appel('/api/produits', 200)
assert len(produits) == 1 and produits[0]['stock'] == 5
assert len(appel('/api/produits?q=Souris', 200)) == 1
assert appel('/api/produits/1', 200)['nom'] == 'Souris de test'
appel('/api/produits/999', 404)
appel('/api/produits/0', 400)
appel('/api/commandes', 415, b'bonjour', 'text/plain')
appel('/api/commandes', 400, b'{')
appel('/api/commandes', 400, {'nom': '', 'email': 'test@example.com', 'produitId': 1, 'quantite': 1})
commande = appel('/api/commandes', 201, {'nom': 'Test', 'email': 'test@example.com', 'produitId': 1, 'quantite': 2})
assert commande['commandeId'] > 0
assert appel('/api/produits/1', 200)['stock'] == 3
appel('/api/commandes', 409, {'nom': 'Test', 'email': 'test@example.com', 'produitId': 1, 'quantite': 4})
appel('/api/commandes', 404, {'nom': 'Test', 'email': 'test@example.com', 'produitId': 999, 'quantite': 1})
assert appel('/api/produits/1', 200)['stock'] == 3
print('Tous les échanges HTTP ont réussi sur la base isolée.')
