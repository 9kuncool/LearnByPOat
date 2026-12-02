package com.example.noai_test_app.model

fun calcBill(lastMonth: Int, thisMonth: Int): Int {
    if (thisMonth < lastMonth) {
        return -1
    }

    val unitsUsed = thisMonth - lastMonth
    var money = 0

    if (unitsUsed <= 10) {
        money = unitsUsed * 5
    } else if (unitsUsed <= 20) {
        money = (10 * 5) + ((unitsUsed - 10) * 7)
    } else {
        money = (10 * 5) + (10 * 7) + ((unitsUsed - 20) * 9)
    }

    return money
}
