import apiClient from './apiClient'
import type { Product, CreateProductRequest, UpdateProductRequest } from '../types/product'
export const productService = {
  async getAll(): Promise<Product[]> { return (await apiClient.get<Product[]>('/products')).data },
  async getById(id: number): Promise<Product> { return (await apiClient.get<Product>(`/products/${id}`)).data },
  async create(data: CreateProductRequest): Promise<Product> { return (await apiClient.post<Product>('/products', data)).data },
  async update(id: number, data: UpdateProductRequest): Promise<Product> { return (await apiClient.put<Product>(`/products/${id}`, data)).data },
  async deactivate(id: number): Promise<void> { await apiClient.delete(`/products/${id}`) },
}
