package com.mmbazaar.admin.data.supplierproducts

import com.mmbazaar.admin.core.model.Product as ProductDto
import com.mmbazaar.admin.domain.supplierproducts.Product as SupplierProduct

/** Explicit boundary mapper between Supabase transport DTO and own-catalog domain. */
internal object SupplierProductMapper {
    fun toDomain(value: ProductDto) = SupplierProduct(
        id=value.id,title=value.title,price=value.price,old_price=value.old_price,
        purchase_price=value.purchase_price,brand=value.brand,description=value.description,
        category_id=value.category_id,category_locked=value.category_locked,
        category_confidence=value.category_confidence,category_match_type=value.category_match_type,
        category_review_status=value.category_review_status,supplier_category_raw=value.supplier_category_raw,
        supplier_id=value.supplier_id,supplier_product_id=value.supplier_product_id,stock=value.stock,
        image_url=value.image_url,image_gallery=value.image_gallery,sizes=value.sizes,colors=value.colors,
        variant_stock=value.variant_stock,is_flash_sale=value.is_flash_sale,flash_ends_at=value.flash_ends_at,
        avg_rating=value.avg_rating,review_count=value.review_count,is_active=value.is_active,created_at=value.created_at
    )
    fun toDto(value: SupplierProduct) = ProductDto(
        id=value.id,title=value.title,price=value.price,old_price=value.old_price,
        purchase_price=value.purchase_price,brand=value.brand,description=value.description,
        category_id=value.category_id,category_locked=value.category_locked,
        category_confidence=value.category_confidence,category_match_type=value.category_match_type,
        category_review_status=value.category_review_status,supplier_category_raw=value.supplier_category_raw,
        supplier_id=value.supplier_id,supplier_product_id=value.supplier_product_id,stock=value.stock,
        image_url=value.image_url,image_gallery=value.image_gallery,sizes=value.sizes,colors=value.colors,
        variant_stock=value.variant_stock,is_flash_sale=value.is_flash_sale,flash_ends_at=value.flash_ends_at,
        avg_rating=value.avg_rating,review_count=value.review_count,is_active=value.is_active,created_at=value.created_at
    )
}
