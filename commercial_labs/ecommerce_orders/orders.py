import json

class OrderEngine:
    def __init__(self):
        self.inv = {}
        self.orders = []

    def add_sku(self, sku, name, paise, stock):
        self.inv[sku] = {"name": name, "paise": paise, "stock": stock}

    def place(self, oid, sku, qty):
        p = self.inv.get(sku)
        if not p or p["stock"] < qty:
            return {"order": oid, "status": "REJECTED", "reason": "Insufficient stock"}
        p["stock"] -= qty
        o = {"order": oid, "status": "CONFIRMED", "sku": sku, "qty": qty, "total_rs": (p["paise"] * qty) / 100}
        self.orders.append(o)
        return o

if __name__ == "__main__":
    e = OrderEngine()
    e.add_sku("SKU-1", "Sensor Board", 99900, 4)
    print(json.dumps([e.place("ORD-1", "SKU-1", 2), e.place("ORD-2", "SKU-1", 3)], indent=2))
