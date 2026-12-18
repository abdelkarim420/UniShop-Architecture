"""Démarre trois processus et vérifie leurs échanges sur des bases temporaires."""
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import time
import uuid
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
MAINS = {"catalogue": "tn.unishop.catalogue.CatalogueMain", "stock": "tn.unishop.stock.StockMain",
         "commandes": "tn.unishop.commandes.CommandesMain"}


def appel(url, corps=None):
    data = None if corps is None else json.dumps(corps).encode()
    requete = Request(url, data=data, headers={"Content-Type": "application/json"})
    try:
        with urlopen(requete, timeout=12) as reponse:
            return reponse.status, json.load(reponse)
    except HTTPError as erreur:
        return erreur.code, json.load(erreur)


def ports_libres():
    sockets = [socket.socket() for _ in range(3)]
    try:
        for s in sockets:
            s.bind(("127.0.0.1", 0))
        return dict(zip(MAINS, [s.getsockname()[1] for s in sockets]))
    finally:
        for s in sockets:
            s.close()


def main():
    ports = ports_libres()
    urls = {nom: f"http://127.0.0.1:{port}" for nom, port in ports.items()}
    processus = {}
    with tempfile.TemporaryDirectory() as dossier:
        env = dict(os.environ, UNISHOP_DATA_DIR=dossier, UNISHOP_HOST="127.0.0.1",
                   UNISHOP_CATALOGUE_PORT=str(ports["catalogue"]), UNISHOP_STOCK_PORT=str(ports["stock"]),
                   UNISHOP_COMMANDES_PORT=str(ports["commandes"]), UNISHOP_CATALOGUE_URL=urls["catalogue"],
                   UNISHOP_STOCK_URL=urls["stock"])

        def demarrer(nom):
            chemin = ROOT / nom / "target"
            cp = os.pathsep.join([str(chemin / "classes"), str(chemin / "dependency/*")])
            with open(Path(dossier) / (nom + ".log"), "a", encoding="utf-8") as journal:
                processus[nom] = subprocess.Popen(["java", "-cp", cp, MAINS[nom]], env=env,
                                                  stdout=journal, stderr=subprocess.STDOUT)
            for _ in range(100):
                if processus[nom].poll() is not None:
                    break
                try:
                    if appel(urls[nom] + "/health")[0] == 200:
                        return
                except (URLError, TimeoutError):
                    time.sleep(0.3)
            raise RuntimeError((Path(dossier) / (nom + ".log")).read_text(encoding="utf-8"))

        def arreter(nom):
            p = processus.pop(nom)
            p.terminate()
            try:
                p.wait(timeout=8)
            except subprocess.TimeoutExpired:
                p.kill()
                p.wait()
        try:
            for nom in MAINS:
                demarrer(nom)
            cat, stock, commandes = (urls[n] for n in MAINS)
            code, produits = appel(cat + "/produits")
            assert code == 200 and len(produits) == 4
            code, produits = appel(cat + "/produits?" + urlencode({"q": "souris"}))
            assert code == 200 and len(produits) == 1 and produits[0]["id"] == 2
            assert appel(cat + "/produits/999")[0] == 404
            assert appel(stock + "/stocks/1")[1]["disponible"] == 12
            demande = {"id": str(uuid.uuid4()), "nom": "Client test", "email": "test@example.org", "produitId": 1, "quantite": 2}
            code, commande = appel(commandes + "/commandes", demande)
            assert code == 201 and commande["statut"] == "CONFIRMEE" and commande["total"] == 3798
            assert appel(stock + "/stocks/1")[1]["disponible"] == 10
            assert appel(commandes + "/commandes", demande)[0] == 200
            assert appel(stock + "/stocks/1")[1]["disponible"] == 10
            assert appel(commandes + "/commandes", dict(demande, quantite=3))[0] == 409
            assert appel(commandes + "/commandes/" + demande["id"])[1]["statut"] == "CONFIRMEE"
            refus = dict(demande, id=str(uuid.uuid4()), quantite=100)
            assert appel(commandes + "/commandes", refus)[0] == 409
            assert appel(stock + "/stocks/1")[1]["disponible"] == 10
            assert appel(commandes + "/commandes", dict(demande, id=str(uuid.uuid4()), produitId=999))[0] == 404
            assert appel(commandes + "/commandes", dict(demande, quantite=0))[0] == 400
            annuler = commandes + "/commandes/" + demande["id"] + "/annuler"
            assert appel(annuler, {})[1]["statut"] == "ANNULEE"
            assert appel(annuler, {})[0] == 200
            assert appel(stock + "/stocks/1")[1]["disponible"] == 12
            arreter("stock")
            attente = dict(demande, id=str(uuid.uuid4()), quantite=1)
            assert appel(commandes + "/commandes", attente)[0] == 503
            assert appel(commandes + "/commandes/" + attente["id"])[1]["statut"] == "EN_ATTENTE"
            demarrer("stock")
            assert appel(commandes + "/commandes", attente)[1]["statut"] == "CONFIRMEE"
            assert appel(stock + "/stocks/1")[1]["disponible"] == 11
            arreter("commandes")
            demarrer("commandes")
            assert appel(commandes + "/commandes/" + attente["id"])[1]["statut"] == "CONFIRMEE"
            print("OK : catalogue, recherche, commande, stock, répétition, refus, annulation, reprise et persistance.")
        finally:
            for nom in list(processus):
                arreter(nom)


if __name__ == "__main__":
    main()
