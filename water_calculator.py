def calc_bill(last_month: int, this_month: int) -> int:
    if this_month < last_month:
        return -1

    units_used = this_month - last_month
    money = 0

    if units_used <= 10:
        money = units_used * 5
    elif units_used <= 20:
        money = (10 * 5) + ((units_used - 10) * 7)
    else:
        money = (10 * 5) + (10 * 7) + ((units_used - 20) * 9)

    return money


if __name__ == "__main__":
    # ตัวอย่างการทดสอบใช้งาน
    print(f"{calc_bill(310, 340)} บาท")
