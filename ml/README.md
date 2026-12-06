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
| `modelo/colunas.joblib` | Lista das 27 colunas, na ordem usada no treino |
| `api/` | Serviço FastAPI que o backend Java chama para avaliar cada transferência |

## Resumo do modelo

- Algoritmo: Random Forest
- Validação cruzada: precisão 1,000 e recall 0,825
- Variável mais importante: `prop_saldo` (quanto do saldo a transação leva)
- Decisão: probabilidade de 0,5 ou mais bloqueia, entre 0,3 e 0,5 pede confirmação, abaixo de 0,3 libera