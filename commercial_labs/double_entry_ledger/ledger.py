import json

class Ledger:
    def __init__(self):
        self.acc = {"CASH ": 0, "BANK": 0, "REVENUE": 0, "EXPENSE": 0}
        self.tx = []

    def post(self, dr, cr, paise, memo=""):
        assert paise > 0
        self.acc[dr] = self.acc.get(dr, 0) + paise
        self.acc[cr] = self.acc.get(cr, 0) - paise
        self.tx.append({"debit": dr, "credit": cr, "amount_rs": paise / 100, "memo": memo})

    def report(self):
        return {"balanced": sum(self.acc.values()) == 0, "balances_rs": {k: v / 100 for k, v in self.acc.items()}, "entries": self.tx}

if __name__ == "__main__":
    l = Ledger()
    l.post("BANK", "REVENUE", 2500000, "Client Invoice #101")
    l.post("EXPENSE", "BANK", 450000, "Server and Tools")
    print(json.dumps(l.report(), indent=2))
