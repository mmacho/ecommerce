import { expect, test } from '../fixtures/test';

test.describe('Catálogo', () => {
  test('filtra por categoría y disponibilidad', async ({ catalog }) => {
    await catalog.goto();

    await catalog.filterCategory('audio');
    await expect(catalog.card('Auriculares Aurora')).toBeVisible();
    await expect(catalog.card('Teclado Mecánico K68')).toHaveCount(0);

    await catalog.onlyInStock();
    await expect(catalog.card('Tocadiscos Retro')).toHaveCount(0);
    await expect(catalog.card('Auriculares Aurora')).toBeVisible();
  });

  test('busca, pagina y muestra el estado vacío', async ({ catalog }) => {
    await catalog.goto();

    await expect(catalog.pageIndicator()).toHaveText(/Página 1 de 2/);
    await catalog.nextPage();
    await expect(catalog.pageIndicator()).toHaveText(/Página 2 de 2/);

    await catalog.search('altavoz');
    await expect(catalog.cards).toHaveCount(1);
    await expect(catalog.card('Altavoz Mini Beat')).toBeVisible();

    await catalog.search('zzzz-no-existe');
    await expect(catalog.cards).toHaveCount(0);
    await expect(catalog.emptyState()).toBeVisible();
  });
  test('limpia filtros visibles y restaura el listado', async ({ catalog }) => {
    await catalog.goto();

    await catalog.search('altavoz');
    await expect(catalog.cards).toHaveCount(1);
    await catalog.filterCategory('audio');
    await catalog.onlyInStock();

    await catalog.reset();

    await expect(catalog.searchInput()).toHaveValue('');
    await expect(catalog.categorySelect()).toHaveValue('');
    await expect(catalog.inStockCheckbox()).not.toBeChecked();
    await expect(catalog.cards.first()).toBeVisible();
  });
});
