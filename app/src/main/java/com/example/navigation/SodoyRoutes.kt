package com.example.navigation

object SodoyRoutes {
    const val HOME = "home"
    const val SHOPS = "shops"
    const val ORDERS = "orders"
    const val PRODUCTS = "products"
    const val SETTINGS = "settings"

    const val SHOP_FORM = "shop_form?shopId={shopId}"
    fun shopForm(shopId: Long? = null): String =
        if (shopId != null) "shop_form?shopId=$shopId" else "shop_form?shopId=-1"

    const val SHOP_DETAIL = "shop_detail/{shopId}"
    fun shopDetail(shopId: Long): String = "shop_detail/$shopId"

    const val PRODUCT_FORM = "product_form?productId={productId}&lockOnExit={lockOnExit}"
    fun productForm(productId: Long? = null, lockOnExit: Boolean = true): String =
        "product_form?productId=${productId ?: -1L}&lockOnExit=$lockOnExit"

    const val NEW_ORDER = "new_order?shopId={shopId}&editOrderId={editOrderId}"
    fun newOrder(shopId: Long? = null, editOrderId: Long? = null): String =
        "new_order?shopId=${shopId ?: -1L}&editOrderId=${editOrderId ?: -1L}"

    const val ORDER_DETAIL = "order_detail/{orderId}"
    fun orderDetail(orderId: Long): String = "order_detail/$orderId"

    const val DUE_COLLECTION = "due_collection?shopId={shopId}"
    fun dueCollection(shopId: Long? = null): String =
        "due_collection?shopId=${shopId ?: -1L}"

    const val DAILY_REPORT = "daily_report"
    const val ROUTE_REPORT = "route_report"
    const val ADVANCED_REPORTS = "advanced_reports"
    const val GLOBAL_SEARCH = "global_search"
    const val ADMIN_PANEL = "admin_panel"
}
