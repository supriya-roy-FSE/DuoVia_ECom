import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { ProductCategory, Size, TShirtProduct } from '../models/tshirt.model';
import { environment } from '../../environments/environment';

export type Category = ProductCategory;

export interface CategoryLoadState {
  loading: boolean;
  error: boolean;
}

interface CategoryProductResponse {
  id: string;
  name: string;
  imageUrl: string;
  price: number;
  sizeOptions: Size[];
}

const CATEGORIES: Category[] = ['men', 'women', 'kids', 'religious', 'pet', 'life'];
const DEFAULT_SIZES: Size[] = ['S', 'M', 'L', 'XL', 'XXL'];

@Injectable({ providedIn: 'root' })
export class ProductService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/api`;
  private readonly catalog = signal<Record<Category, TShirtProduct[]>>(this.createEmptyCatalog());
  private readonly categoryStates = signal<Record<Category, CategoryLoadState>>(this.createInitialStates());
  private readonly requestSequence = new Map<Category, number>();

  getProductsByCategory(category: Category): TShirtProduct[] {
    return this.catalog()[category];
  }

  getCategoryLoadState(category: Category): CategoryLoadState {
    return this.categoryStates()[category];
  }

  getProductById(category: Category, productId: string): TShirtProduct | undefined {
    return this.catalog()[category].find(product => product.id === productId);
  }

  isValidCategory(value: string): value is Category {
    return CATEGORIES.includes(value as Category);
  }

  loadCategoryProducts(category: Category): Observable<TShirtProduct[]> {
    const requestId = (this.requestSequence.get(category) ?? 0) + 1;
    this.requestSequence.set(category, requestId);
    this.setCategoryState(category, { loading: true, error: false });
    return this.http.get<CategoryProductResponse[]>(`${this.baseUrl}/public/categories/${category}/products`).pipe(
      map(products => products.map(product => this.toProduct(category, product))),
      tap(products => {
        if (this.requestSequence.get(category) === requestId) {
          this.catalog.update(current => ({ ...current, [category]: products }));
          this.setCategoryState(category, { loading: false, error: false });
        }
      }),
      catchError(() => {
        if (this.requestSequence.get(category) === requestId) {
          this.catalog.update(current => ({ ...current, [category]: [] }));
          this.setCategoryState(category, { loading: false, error: true });
        }
        return of([]);
      })
    );
  }

  private toProduct(category: Category, response: CategoryProductResponse): TShirtProduct {
    const imageUrl = `${environment.apiBaseUrl}${response.imageUrl}`;
    const name = response.name.replace(/\.[^.\/]+$/, '') || response.name;
    return {
      id: response.id,
      sku: response.id,
      name,
      category,
      fabricSpecs: 'Product specifications available on request',
      description: `${name} from the ${category} collection.`,
      basePrice: response.price,
      sizeOptions: response.sizeOptions?.length ? response.sizeOptions : DEFAULT_SIZES,
      tags: [category],
      thumbnailImages: [imageUrl],
      mainImageUrl: imageUrl
    };
  }

  private setCategoryState(category: Category, state: CategoryLoadState): void {
    this.categoryStates.update(current => ({ ...current, [category]: state }));
  }

  private createEmptyCatalog(): Record<Category, TShirtProduct[]> {
    return { men: [], women: [], kids: [], religious: [], pet: [], life: [] };
  }

  private createInitialStates(): Record<Category, CategoryLoadState> {
    return {
      men: { loading: false, error: false },
      women: { loading: false, error: false },
      kids: { loading: false, error: false },
      religious: { loading: false, error: false },
      pet: { loading: false, error: false },
      life: { loading: false, error: false }
    };
  }
}
