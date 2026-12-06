from typing import Literal
from pathlib import Path

import joblib
import pandas as pd

from fastapi import FastAPI
from pydantic import BaseModel, Field


class TransacaoEntrada(BaseModel):
    valor: float = Field(gt=0, description="Valor da transação em reais")
    saldo_antes: float = Field(gt=0, description="Saldo da conta antes da transação")
    transacoes_24h: int = Field(ge=0, description="Quantidade de transações da conta nas últimas 24h")
    idade_cliente: int = Field(ge=18, le=120)
    tipo_conta: Literal["corrente", "poupança"]
    tipo_transacao: Literal["transferencia", "saque", "deposito"]
    modalidade: Literal["pix", "ted", "nao_se_aplica"]
    categoria: Literal["salario", "transporte", "contas", "mercado", "saude", "familia", "deposito", "educacao", "lazer", "outros", "nao_informada"]
    destino_novo: Literal["sim", "nao"]
    idade_conta_destino_dias: int = Field (ge=-1, description="-1 quando não há conta de destino")


class Previsao(BaseModel):
    probabilidade: float
    decisao: Literal["LIBERAR", "CONFIRMAR", "BLOQUEAR"]


PASTA_MODELO = Path(__file__).resolve().parent.parent / "modelo"

modelo = joblib.load(PASTA_MODELO /  "modelo_fraude.joblib")
colunas = joblib.load(PASTA_MODELO / "colunas_modelo.joblib")

app = FastAPI(
    title="Conta com Elas - Serviço de fraude",
    description="Avalia o risco de fraude de uma transação.",
)


def montar_linha(transacao: TransacaoEntrada) -> pd.DataFrame:
    dados = pd.DataFrame([transacao.model_dump()])

    dados["prop_saldo"] = dados["valor"] / dados["saldo_antes"]

    linha = pd.get_dummies(dados, dtype=int)

    return linha.reindex(columns=colunas, fill_value=0)


@app.get("/saude")
def saude():
    return {"status": "ok", "colunas_do_modelo": len(colunas)}


@app.post("/prever", response_model=Previsao)
def prever(transacao: TransacaoEntrada):
    linha = montar_linha(transacao)
    probabilidade = float(modelo.predict_proba(linha)[0, 1])

    if probabilidade >= 0.5:
        decisao = "BLOQUEAR"
    elif probabilidade >= 0.3:
        decisao = "CONFIRMAR"
    else:
        decisao = "LIBERAR"

    return Previsao(probabilidade=round(probabilidade, 4), decisao=decisao)