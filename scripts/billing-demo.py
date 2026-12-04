"""Receptor de desenvolvimento: python3 scripts/billing-demo.py.
Guarda a maior revisão em memória; reiniciar descarta o estado. Não processa pagamentos.
"""
from http.server import BaseHTTPRequestHandler, HTTPServer
import json

revisoes = {}
eventos = set()

class Handler(BaseHTTPRequestHandler):
    def do_POST(self):
        if self.path != '/cobrancas':
            self.send_error(404)
            return
        try:
            payload = json.loads(self.rfile.read(int(self.headers.get('Content-Length', '0'))))
            evento = self.headers['Idempotency-Key']
            matricula = payload['matriculaId']
            revisao = int(payload['revisao'])
            if not evento or evento != payload['eventoId']:
                raise ValueError('Idempotency-Key inválida')
            if evento not in eventos and revisao > revisoes.get(matricula, {}).get('revisao', 0):
                revisoes[matricula] = payload
                print(f"Matrícula {matricula}: revisão {revisao}, {len(payload['ofertas'])} disciplinas", flush=True)
            eventos.add(evento)
            self.send_response(204)
            self.end_headers()
        except (ValueError, KeyError, TypeError):
            self.send_error(400)

if __name__ == '__main__':
    print('Receptor de demonstração em http://localhost:8090/cobrancas', flush=True)
    HTTPServer(('127.0.0.1', 8090), Handler).serve_forever()
