"""Testes do serviço de previsão de fraude (ml/api/main.py).

Rodar dentro da pasta ml/:  python -m pytest
"""
import numpy as np
import pytest
from fastapi.testclient import TestClient

import api.main as servico

cliente = TestClient(servico.app)


def transacao(**alteracoes):
    """Transação comum de conta corrente; cada teste muda só o que importa."""
    dados = {
        "valor": 100,
        "saldo_antes": 3000,
        "transacoes_24h": 1,
        "idade_cliente": 35,
        "tipo_conta": "corrente",
        "tipo_transacao": "transferencia",
        "modalidade": "pix",
        "categoria": "outros",
        "destino_novo": "nao",
        "idade_conta_destino_dias": 400,
    }
    dados.update(alteracoes)
    return dados


# Serviço no ar

def test_saude_confirma_que_o_modelo_carregou_com_27_colunas():
    resposta = cliente.get("/saude")

    assert resposta.status_code == 200
    assert resposta.json() == {"status": "ok", "colunas_do_modelo": 27}


# Modelo real: os padrões encontrados no Projeto 3

def test_transferencia_comum_e_liberada():
    resposta = cliente.post("/prever", json=transacao())

    assert resposta.status_code == 200
    assert resposta.json()["decisao"] == "LIBERAR"


def test_esvaziar_a_poupanca_para_conta_nova_e_bloqueado():
    # Padrão principal do golpe: levar quase todo o saldo da poupança de uma vez
    resposta = cliente.post("/prever", json=transacao(
        valor=1900, saldo_antes=2000, tipo_conta="poupanca",
        destino_novo="sim", idade_conta_destino_dias=5,
    ))

    assert resposta.json()["decisao"] == "BLOQUEAR"
    assert resposta.json()["probabilidade"] >= 0.5


def test_muitas_operacoes_em_24h_e_quase_todo_o_saldo_e_bloqueado():
    # Cenário da Cida nos dados de demonstração
    resposta = cliente.post("/prever", json=transacao(
        valor=2700, saldo_antes=3000, transacoes_24h=16, idade_cliente=68,
        destino_novo="sim", idade_conta_destino_dias=45, categoria="nao_informada",
    ))

    assert resposta.json()["decisao"] == "BLOQUEAR"


def test_quase_todo_o_saldo_para_conta_nova_pede_confirmacao():
    # Cenário Ana -> Rafa nos dados de demonstração
    resposta = cliente.post("/prever", json=transacao(
        valor=2700, saldo_antes=3000, idade_cliente=34,
        destino_novo="sim", idade_conta_destino_dias=60, categoria="nao_informada",
    ))

    assert resposta.json()["decisao"] == "CONFIRMAR"
    assert 0.3 <= resposta.json()["probabilidade"] < 0.5


# Limiares de decisão (modelo substituído por um falso)

class ModeloFalso:
    def __init__(self, probabilidade):
        self.probabilidade = probabilidade

    def predict_proba(self, linha):
        return np.array([[1 - self.probabilidade, self.probabilidade]])


@pytest.mark.parametrize("probabilidade, decisao", [
    (0.0, "LIBERAR"),
    (0.29, "LIBERAR"),
    (0.3, "CONFIRMAR"),
    (0.49, "CONFIRMAR"),
    (0.5, "BLOQUEAR"),
    (1.0, "BLOQUEAR"),
])
def test_limiares_de_decisao(monkeypatch, probabilidade, decisao):
    monkeypatch.setattr(servico, "modelo", ModeloFalso(probabilidade))

    resposta = cliente.post("/prever", json=transacao())

    assert resposta.json() == {"probabilidade": probabilidade, "decisao": decisao}


# Preparação dos dados

def test_prop_saldo_e_calculada_e_as_colunas_seguem_a_ordem_do_treino():
    linha = servico.montar_linha(servico.TransacaoEntrada(**transacao(valor=750, saldo_antes=3000)))

    assert list(linha.columns) == list(servico.colunas)
    assert linha["prop_saldo"].iloc[0] == pytest.approx(0.25)


# Validação da entrada

@pytest.mark.parametrize("campo, valor", [
    ("valor", 0),
    ("saldo_antes", 0),
    ("idade_cliente", 17),
    ("tipo_conta", "investimento"),
    ("categoria", "aposta"),
    ("destino_novo", "talvez"),
])
def test_entrada_invalida_e_recusada_com_422(campo, valor):
    resposta = cliente.post("/prever", json=transacao(**{campo: valor}))

    assert resposta.status_code == 422
