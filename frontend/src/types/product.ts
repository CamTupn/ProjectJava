export type ProductStatus = 'ACTIVE' | 'INACTIVE'
export interface Product {
  id: number
  tenantId: number
  tenantName?: string
  sku: string
  name: string
  description: string | null
  fragranceNotes: string | null
  imageUrl: string | null
  price: number
  volumePerSprayMl: number
  status: ProductStatus
  createdAt: string
  updatedAt: string
}
export interface UpdateProductRequest {
  name: string
  description: string
  fragranceNotes: string
  imageUrl: string
  price: number
  volumePerSprayMl: number
}
export interface CreateProductRequest extends UpdateProductRequest {
  tenantId?: number
  sku: string
  status?: ProductStatus
}
export type ProductRequest = CreateProductRequest
export const PRODUCT_STATUS_LABELS = { ACTIVE: 'Đang hoạt động / Active', INACTIVE: 'Ngừng hoạt động / Inactive' }
