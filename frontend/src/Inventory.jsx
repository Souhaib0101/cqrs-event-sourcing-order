import { useState } from 'react';
import { awaitProjection, request } from './api';
import { amount, Choice, Feedback, Field, PRODUCT_LABEL, projectionNotice, Table, usePanel } from './components';

const emptyProduct = { categoryId: '', name: '', price: '', stock: '', status: 'AVAILABLE' };

export default function Inventory() {
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [product, setProduct] = useState(emptyProduct);
  const [editing, setEditing] = useState(null);
  const load = async () => {
    const [nextCategories, nextProducts] = await Promise.all([request('/inventory/categories'), request('/inventory/products')]);
    setCategories(nextCategories);
    setProducts(nextProducts);
  };
  const panel = usePanel(load);
  const input = key => ({ value: product[key], onChange: e => setProduct({ ...product, [key]: e.target.value }) });
  const reset = () => { setProduct(emptyProduct); setEditing(null); };

  const addCategory = event => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    void panel.perform(async () => {
      const { id } = await request('/inventory/categories', 'POST', data);
      form.reset();
      panel.setNotice(projectionNotice(await awaitProjection(`/inventory/categories/${id}`)));
      await load();
    });
  };

  const saveProduct = event => {
    event.preventDefault();
    const data = { ...product, name: product.name.trim(), price: Number(product.price), stock: Number(product.stock) };
    void panel.perform(async () => {
      const { id } = await request(editing ? `/inventory/products/${editing}` : '/inventory/products', editing ? 'PUT' : 'POST', data);
      reset();
      panel.setNotice(projectionNotice(await awaitProjection(`/inventory/products/${id}`, item =>
        Object.keys(data).every(key => item[key] === data[key]))));
      await load();
    });
  };

  return <section aria-labelledby="catalog-title">
    <h2 id="catalog-title">Catalogue et stock</h2>
    <Feedback {...panel} />
    <div className="two-cards">
      <div className="card"><h3>Nouvelle catégorie</h3>
        <form className="form-grid" onSubmit={addCategory}>
          <Field label="Nom" name="name" maxLength="120" />
          <Field label="Description" name="description" maxLength="500" />
          <div className="actions"><button disabled={panel.busy}>Ajouter la catégorie</button></div>
        </form>
        <ul className="category-list">{categories.map(category => <li key={category.id}><b>{category.name}</b> — {category.description}</li>)}</ul>
      </div>
      <div className="card"><h3>{editing ? 'Modifier le produit' : 'Nouveau produit'}</h3>
        <form className="form-grid" onSubmit={saveProduct}>
          <Choice label="Catégorie" {...input('categoryId')}><option value="">Choisir</option>
            {categories.map(({ id, name }) => <option value={id} key={id}>{name}</option>)}
          </Choice>
          <Field label="Nom" maxLength="120" {...input('name')} />
          <Field label="Prix (MAD)" type="number" min="0" max="999999.99" step="0.01" {...input('price')} />
          <Field label="Quantité en stock" type="number" min="0" max="2147483647" {...input('stock')} />
          <Choice label="État" {...input('status')}>{Object.entries(PRODUCT_LABEL).map(([value, label]) =>
            <option key={value} value={value}>{label}</option>)}</Choice>
          <div className="actions"><button disabled={panel.busy || categories.length === 0}>Enregistrer</button>
            {editing && <button type="button" className="secondary" onClick={reset}>Annuler</button>}</div>
        </form>
      </div>
    </div>
    <div className="card">
      <div className="section-head"><h3>Produits</h3><button className="secondary" disabled={panel.busy} onClick={() => panel.perform(load)}>Actualiser</button></div>
      <Table columns={['Produit', 'Catégorie', 'Prix', 'Stock', 'État', '']} rows={products.map(({ id, ...data }) => ({
        id, cells: [data.name, categories.find(cat => cat.id === data.categoryId)?.name ?? '—', amount(data.price), data.stock,
          <span className="tag">{PRODUCT_LABEL[data.status]}</span>, <button className="secondary" disabled={panel.busy} onClick={() => {
            setEditing(id); setProduct(data);
          }}>Modifier</button>],
      }))} />
    </div>
  </section>;
}
