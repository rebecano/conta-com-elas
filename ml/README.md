# Modelo de detecção de fraude

O modelo usado aqui foi desenvolvido no **Projeto 3 do bootcamp #elastech**
(detector de fraudes do Banco Elas), pela Equipe 8.

- Repositório original: https://github.com/estrmrnd/banco-elas-tech-8

## O que tem nesta pasta

| Arquivo | O que é |
|---|---|
| `banco_elas_equipe_8.ipynb` | Análise, testes de hipótese e treino do modelo (cópia do Projeto 3) |
| `transacoes_equipe_10.csv` | Base de transações usada no treino |
| `requirements.txt` | Bibliotecas Python do notebook e da API |
| `modelo/modelo_fraude.joblib` | Modelo treinado (Random Forest) |
| `modelo/colunas_modelo.joblib` | Lista das 27 colunas, na ordem usada no treino |
| `api/main.py` | Serviço FastAPI que o backend Java chama para avaliar cada transferência |

## Resumo do modelo

- Algoritmo: Random Forest
- Validação cruzada: precisão 1,000 e recall 0,825
- Variável mais importante: `prop_saldo` (quanto do saldo a transação leva)
- Decisão: probabilidade de 0,5 ou mais bloqueia, entre 0,3 e 0,5 pede confirmação, abaixo de 0,3 libera

## Como rodar a API

```powershell
cd ml
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn api.main:app --reload
```

- Documentação interativa: http://localhost:8000/docs
- `GET /saude`: confirma que o modelo carregou (27 colunas)
- `POST /prever`: recebe os dados brutos da transação e devolve a probabilidade e a decisão

Exemplo de entrada:
```json
{
  "valor": 2700,
  "saldo_antes": 3000,
  "transacoes_24h": 3,
  "idade_cliente": 68,
  "tipo_conta": "corrente",
  "tipo_transacao": "transferencia",
  "modalidade": "pix",
  "categoria": "familia",
  "destino_novo": "sim",
  "idade_conta_destino_dias": 30
}
```

O Java envia os dados brutos; a API calcula o `prop_saldo`, faz o one-hot e organiza as 27 colunas na ordem do treino.

## Testes

Os testes ficam em `tests` e rodam também no GitHub Actions a cada push.

```powershell
cd ml
pip install pytest httpx
python -m pytest -v
```

Eles conferem que o modelo carrega, que os padrões do Projeto 3 continuam sendo reconhecidos (esvaziamento da poupança e excesso de operações em 24 horas), os limiares de decisão (0,3 e 0,5), o cálculo da `prop_saldo` e a recusa de entradas inválidas.
