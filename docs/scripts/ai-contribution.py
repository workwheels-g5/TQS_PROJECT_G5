#!/usr/bin/env python3
"""Números da secção 6.6 do QA Manual (análise crítica do contributo da IA, AI5).

Só usa a biblioteca padrão. Lê o JSON dos PRs integrados:

    gh pr list --state merged --limit 200 \
        --json number,title,body,author,mergedAt,baseRefName > prs.json
    python3 docs/scripts/ai-contribution.py prs.json

ou, num só passo (o script chama o `gh` se não receber ficheiro):

    python3 docs/scripts/ai-contribution.py

Como lê cada PR
---------------
* Exclui os PRs de bots (Dependabot e afins).
* IA declarada: caixa assinalada ([x]) na secção "AI use" / "Uso de IA" com
  "AI-assisted" / "Assistido por IA" (ferramenta em "tool: X" / "ferramenta: X"
  ou entre parênteses) ou "Spec-driven generation (AI4)". Se não houver caixa
  mas existir uma secção "AI usage" em texto livre que não diga "no AI", conta
  como declarada, com a ferramenta "não indicada".
* Sem IA declarada: PRs sem nenhuma destas declarações.

Decisões da tabela "AI review" (coluna "Decision" / "Decisão")
--------------------------------------------------
Só se contam as linhas numeradas da tabela que fica sob o título "AI review"
(ou "Revisão por IA", nos PRs escritos em português).
O marcador da decisão é mapeado assim:

    aceites    "Accepted", "Aceite"            (✅; inclui "Accepted, documented")
    rejeitados "Rejected", "Rejeitado"         (❌, sem "for now"/"por agora")
    adiados    "Rejected for now", "for this PR", "para já", "por agora",
               e "⚠️" (aceite com ressalva, a resolver depois)

"Adiado" é um achado recusado neste PR mas assumido como trabalho futuro
(um "Rejected for now" já é, na prática, um adiamento). Uma decisão que não
encaixe em nenhum marcador aparece em "não classificados".
"""

import json
import re
import subprocess
import sys
from collections import Counter

TEMPLATE_COM_TABELA = 28  # primeiro PR com a tabela "AI review" no template
# PRs cuja tabela "AI review" regista pedidos dos revisores humanos e não os de
# uma revisão por IA; os números são dados com e sem eles (ver secção 6.6).
TABELA_DE_REVISORES = {38}
GH_CMD = [
    "gh", "pr", "list", "--state", "merged", "--limit", "200",
    "--json", "number,title,body,author,mergedAt,baseRefName",
]


def carregar():
    if len(sys.argv) > 1:
        with open(sys.argv[1], encoding="utf-8") as f:
            return json.load(f)
    return json.loads(subprocess.run(GH_CMD, check=True, capture_output=True, text=True).stdout)


def e_bot(pr):
    autor = pr.get("author") or {}
    login = (autor.get("login") or "").lower()
    return autor.get("is_bot") or "dependabot" in login or login.endswith("[bot]")


def secao(corpo, titulo_re):
    """Texto de uma secção ## ou ### cujo título casa com titulo_re."""
    m = re.search(
        r"^#{2,3}\s*(?:%s)[^\n]*\n(.*?)(?=^#{2,3}\s|\Z)" % titulo_re,
        corpo, re.S | re.M | re.I)
    return m.group(1) if m else None


def limpar_ferramenta(texto):
    texto = texto.strip().rstrip(".").strip()
    return texto or "não indicada"


def ia_declarada(corpo):
    """Devolve (declarada, ferramentas, spec_driven)."""
    sec = secao(corpo, r"AI use|Uso de IA") or ""
    ferramentas, spec = [], False
    for linha in sec.splitlines():
        if not re.match(r"\s*[-*]\s*\[[xX]\]", linha):
            continue
        if re.search(r"Spec-driven generation \(AI4\)", linha, re.I):
            spec = True
            if not ferramentas:
                ferramentas = ["Claude Code"] if "Claude Code" in linha else []
            continue
        if re.search(r"AI-assisted|Assistido por IA", linha, re.I):
            m = re.search(r"(?:tool|ferramenta):\s*([^)—]+?)\s*\)", linha) \
                or re.search(r"\(([^)]+)\)", linha)
            nome = limpar_ferramenta(m.group(1)) if m else "não indicada"
            nome = re.sub(r"^(?:tool|ferramenta):\s*", "", nome)
            ferramentas += [limpar_ferramenta(t) for t in re.split(r"\s*\+\s*", nome)]
    if ferramentas or spec:
        return True, ferramentas or ["Claude Code"], spec
    livre = secao(corpo, r"AI usage")
    if livre and not re.search(r"\bno AI\b", livre, re.I):
        return True, ["não indicada"], False
    return False, [], False


def decisoes(corpo):
    """Lista de decisões ('aceite' | 'rejeitado' | 'adiado' | '?') da tabela AI review."""
    sec = secao(corpo, r"AI review|Revisão por IA")
    if sec is None:
        return None
    out = []
    for linha in sec.splitlines():
        if not re.match(r"\s*\|\s*\d+\s*\|", linha):
            continue
        celulas = [c.strip() for c in linha.strip().strip("|").split("|")]
        if len(celulas) < 3:
            continue
        d = celulas[2].lower()
        if "⚠" in d or re.search(r"for now|for this pr|para já|por agora", d):
            out.append("adiado")
        elif re.search(r"reject|rejeit|❌", d):
            out.append("rejeitado")
        elif re.search(r"accept|aceit|✅", d):
            out.append("aceite")
        else:
            out.append("?")
    return out


def main():
    prs = sorted(carregar(), key=lambda p: p["number"])
    humanos = [p for p in prs if not e_bot(p)]
    print(f"PRs integrados: {len(prs)} (bots excluídos: {len(prs) - len(humanos)}) -> {len(humanos)} analisados")
    print(f"Último PR: #{humanos[-1]['number']} ({humanos[-1]['mergedAt'][:10]})\n")

    com_ia, sem_ia, spec_prs = [], [], []
    por_ferramenta = Counter()
    prs_da_ferramenta = {}
    duas_ferramentas = []
    info = {}
    for p in humanos:
        ok, tools, spec = ia_declarada(p.get("body") or "")
        info[p["number"]] = (ok, tools, spec)
        if ok:
            com_ia.append(p["number"])
            for t in sorted(set(tools)):
                por_ferramenta[t] += 1
                prs_da_ferramenta.setdefault(t, []).append(p["number"])
            if len(set(tools)) > 1:
                duas_ferramentas.append(p["number"])
        else:
            sem_ia.append(p["number"])
        if spec:
            spec_prs.append(p["number"])

    n = len(humanos)
    print("== IA declarada ==")
    print(f"Com IA declarada: {len(com_ia)}/{n} ({100 * len(com_ia) / n:.0f} %)")
    print(f"Sem IA declarada: {len(sem_ia)}/{n} -> {', '.join('#%d' % x for x in sem_ia)}")
    print("Por ferramenta (um PR com duas ferramentas conta nas duas):")
    for t, c in por_ferramenta.most_common():
        lista = ", ".join("#%d" % x for x in prs_da_ferramenta[t]) if c <= 3 else ""
        print(f"  {t}: {c} {lista}".rstrip())
    print(f"PRs com duas ferramentas: {', '.join('#%d' % x for x in duas_ferramentas) or 'nenhum'}")

    print("\n== Spec-driven generation (AI4) ==")
    print(f"PRs: {', '.join('#%d' % x for x in spec_prs) or 'nenhum'} ({len(spec_prs)})")

    print("\n== Tabela AI review ==")
    total = Counter()
    sem_revisores = Counter()
    com_tabela = []
    for p in humanos:
        d = decisoes(p.get("body") or "")
        if d:  # tabela com pelo menos uma linha
            com_tabela.append(p["number"])
            total.update(d)
            if p["number"] not in TABELA_DE_REVISORES:
                sem_revisores.update(d)
    print(f"PRs com a tabela preenchida: {len(com_tabela)} -> {', '.join('#%d' % x for x in com_tabela)}")
    for titulo, cont in (("Todos os PRs com tabela", total),
                         ("Sem " + ", ".join("#%d" % x for x in sorted(TABELA_DE_REVISORES)), sem_revisores)):
        achados = sum(cont.values())
        print(f"{titulo} - achados: {achados}")
        for chave, rotulo in (("aceite", "aceites"), ("rejeitado", "rejeitados"),
                              ("adiado", "adiados"), ("?", "não classificados")):
            c = cont.get(chave, 0)
            pct = f" ({100 * c / achados:.0f} %)" if achados else ""
            print(f"  {rotulo}: {c}{pct}")

    print(f"\n== PRs com IA, depois do template com a tabela (#{TEMPLATE_COM_TABELA}), sem a tabela ==")
    em_falta = [x for x in com_ia if x > TEMPLATE_COM_TABELA and x not in com_tabela]
    print(f"{len(em_falta)}: {', '.join('#%d' % x for x in em_falta) or 'nenhum'}")
    apos = [x for x in com_ia if x > TEMPLATE_COM_TABELA]
    print(f"(de {len(apos)} PRs com IA depois do #{TEMPLATE_COM_TABELA})")


if __name__ == "__main__":
    main()
