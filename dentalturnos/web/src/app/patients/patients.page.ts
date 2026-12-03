import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../api/api';
import { search } from '../api/fn/patient-search-resource/search';

const PAGE_SIZE = 20;

@Component({
  selector: 'dt-patients-page',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './patients.page.html',
})
export class PatientsPage {
  private readonly api = inject(Api);

  protected readonly typed = signal('');
  private readonly query = signal({ q: '', page: 0 });

  protected readonly patients = resource({
    params: () => this.query(),
    loader: async ({ params }) => {
      const response = await this.api.invoke$Response(search, { q: params.q, page: params.page, size: PAGE_SIZE });
      return { items: response.body, total: Number(response.headers.get('X-Total-Count') ?? response.body.length) };
    },
  });

  protected readonly term = computed(() => this.query().q);
  protected readonly page = computed(() => this.query().page);
  protected readonly items = computed(() => this.patients.value()?.items ?? []);
  protected readonly total = computed(() => this.patients.value()?.total ?? 0);
  protected readonly firstShown = computed(() => this.page() * PAGE_SIZE + 1);
  protected readonly lastShown = computed(() => this.page() * PAGE_SIZE + this.items().length);
  protected readonly hasNext = computed(() => this.lastShown() < this.total());
  protected readonly failed = computed(() => this.patients.status() === 'error');
  protected readonly loading = computed(() => this.patients.isLoading());

  protected submit(event: Event) {
    event.preventDefault();
    this.query.set({ q: this.typed().trim(), page: 0 });
  }

  protected go(delta: number) {
    this.query.update(current => ({ ...current, page: Math.max(0, current.page + delta) }));
  }

  protected retry() {
    this.patients.reload();
  }
}
