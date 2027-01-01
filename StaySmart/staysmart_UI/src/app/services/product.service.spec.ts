import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { ProductService } from './product.service';

describe('ProductService live category catalog', () => {
  let service: ProductService;
  let http: HttpTestingController;
  const apiUrl = `${environment.apiBaseUrl}/api`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(ProductService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('accepts exactly the six configured storefront categories', () => {
    for (const category of ['men', 'women', 'kids', 'religious', 'pet', 'life']) {
      expect(service.isValidCategory(category)).toBe(true);
    }
    expect(service.isValidCategory('unknown')).toBe(false);
  });

  it('maps live Drive records to stable products with the backend image proxy URL', () => {
    const request = service.loadCategoryProducts('religious').subscribe();
    const response = [{
      id: 'drive-file-123',
      name: 'Faith design',
      imageUrl: '/api/public/categories/religious/images/drive-file-123',
      price: 599,
      sizeOptions: ['S', 'M', 'L', 'XL', 'XXL']
    }];

    http.expectOne(`${apiUrl}/public/categories/religious/products`).flush(response);

    expect(service.getProductsByCategory('religious')).toEqual([expect.objectContaining({
      id: 'drive-file-123',
      sku: 'drive-file-123',
      name: 'Faith design',
      category: 'religious',
      basePrice: 599,
      sizeOptions: ['S', 'M', 'L', 'XL', 'XXL'],
      mainImageUrl: `${environment.apiBaseUrl}/api/public/categories/religious/images/drive-file-123`
    })]);
    expect(service.getCategoryLoadState('religious')).toEqual({ loading: false, error: false });
    expect(service.getProductsByCategory('religious')[0].fabricSpecs).toBe('Product specifications available on request');
    request.unsubscribe();
  });

  it('keeps the newest response when category requests complete out of order', () => {
    service.loadCategoryProducts('men').subscribe();
    const older = http.expectOne(`${apiUrl}/public/categories/men/products`);
    service.loadCategoryProducts('men').subscribe();
    const newer = http.expectOne(`${apiUrl}/public/categories/men/products`);

    newer.flush([{ id: 'new', name: 'Newest.png', imageUrl: '/image/new', price: 599, sizeOptions: [] }]);
    older.flush([{ id: 'old', name: 'Older.png', imageUrl: '/image/old', price: 599, sizeOptions: [] }]);

    expect(service.getProductsByCategory('men').map(product => product.id)).toEqual(['new']);
    expect(service.getCategoryLoadState('men')).toEqual({ loading: false, error: false });
  });

  it('replaces the cached collection on the next fetch so newly added products appear', () => {
    service.loadCategoryProducts('pet').subscribe();
    http.expectOne(`${apiUrl}/public/categories/pet/products`).flush([{
      id: 'pet-one', name: 'First.png', imageUrl: '/api/public/categories/pet/images/pet-one', price: 599, sizeOptions: []
    }]);

    service.loadCategoryProducts('pet').subscribe();
    http.expectOne(`${apiUrl}/public/categories/pet/products`).flush([
      { id: 'pet-one', name: 'First.png', imageUrl: '/api/public/categories/pet/images/pet-one', price: 599, sizeOptions: [] },
      { id: 'pet-two', name: 'Second.png', imageUrl: '/api/public/categories/pet/images/pet-two', price: 599, sizeOptions: [] }
    ]);

    expect(service.getProductsByCategory('pet').map(product => product.id)).toEqual(['pet-one', 'pet-two']);
    expect(service.getProductsByCategory('pet')[0].sizeOptions).toEqual(['S', 'M', 'L', 'XL', 'XXL']);
  });

  it('returns an empty collection for an empty folder without marking it as an error', () => {
    service.loadCategoryProducts('life').subscribe();
    http.expectOne(`${apiUrl}/public/categories/life/products`).flush([]);

    expect(service.getProductsByCategory('life')).toEqual([]);
    expect(service.getCategoryLoadState('life')).toEqual({ loading: false, error: false });
  });

  it('keeps a category access failure isolated and exposes a retryable error state', () => {
    service.loadCategoryProducts('women').subscribe();
    http.expectOne(`${apiUrl}/public/categories/women/products`).flush('unavailable', {
      status: 503,
      statusText: 'Service Unavailable'
    });

    expect(service.getProductsByCategory('women')).toEqual([]);
    expect(service.getCategoryLoadState('women')).toEqual({ loading: false, error: true });
    expect(service.getCategoryLoadState('men')).toEqual({ loading: false, error: false });
  });
});