import json

def calc_invoice(items):
    sub_p = 0
    gst_p = 0
    rows = []
    for name, qty, rs, rate in items:
        up = round(rs * 100)
        lp = up * qty
        gp = round(lp * rate / 100)
        cg = gp // 2
        sg = gp - cg
        tot = lp + gp
        sub_p += lp
        gst_p += gp
        rows.append({"item": name, "qty": qty, "base_rs": lp / 100, "cgst_rs": cg / 100, "sgst_rs": sg / 100, "total_rs": tot / 100})
    return {"subtotal_rs": sub_p / 100, "total_gst_rs": gst_p / 100, "grand_total_rs": (sub_p + gst_p) / 100, "lines": rows}

if __name__ == "__main__":
    sample = [("PCT Board", 5, 450.0, 18), ("Power Supply Module", 2, 1250.5, 18)]
    print(json.dumps(calc_invoice(sample), indent=2))
