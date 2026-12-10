
import { useEffect, useState } from "react";

import { Link } from "react-router-dom";

import {
  Plus,
  Pencil,
  Archive,
  Package,
} from "lucide-react";

import toast from "react-hot-toast";

import { catalog } from "../../services/catalogService";

import PermissionGuard from "../../components/admin/PermissionGuard";

import {
  Panel,
  PageHeading,
  inputClass,
  primaryButton,
  secondaryButton,
  money,
  errorMessage,
} from "../../components/admin/CatalogUI";

export default function Products() {

  // =====================================================
  // 1. STATE MANAGEMENT
  // =====================================================

  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [brandId, setBrandId] = useState("");

  const [categories, setCategories] = useState([]);
  const [brands, setBrands] = useState([]);

  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [archivingId, setArchivingId] = useState(null);

  const [data, setData] = useState({
    content: [],
    totalPages: 0,
    totalElements: 0,
  });


  // =====================================================
  // 2. LOAD CATEGORIES AND BRANDS
  // =====================================================

  useEffect(() => {

    let active = true;

    Promise.all([
      catalog.categories(),
      catalog.brands(),
    ])

      .then(([categoryResult, brandResult]) => {

        if (!active) return;

        setCategories(categoryResult ?? []);
        setBrands(brandResult ?? []);

      })

      .catch((err) => {

        if (active) {
          toast.error(errorMessage(err));
        }

      });

    return () => {
      active = false;
    };

  }, []);


  // =====================================================
  // 3. LOAD PRODUCTS
  // =====================================================

  useEffect(() => {

    let cancelled = false;

    setLoading(true);
    setError("");

    const timer = setTimeout(async () => {

      try {

        const result = await catalog.products({
          search,
          status,
          categoryId: categoryId || undefined,
          brandId: brandId || undefined,
          page,
          size: 10,
        });

        if (!cancelled) {

          setData({
            content: result?.content ?? [],
            totalPages: result?.totalPages ?? 0,
            totalElements: result?.totalElements ?? 0,
          });

        }

      } catch (err) {

        if (!cancelled) {

          const message = errorMessage(err);

          setError(message);
          toast.error(message);

        }

      } finally {

        if (!cancelled) {
          setLoading(false);
        }

      }

    }, 300);

    return () => {
      cancelled = true;
      clearTimeout(timer);
    };

  }, [
    search,
    status,
    categoryId,
    brandId,
    page,
    revision,
  ]);


  // =====================================================
  // 4. ARCHIVE PRODUCT
  // =====================================================

  const archive = async (id) => {

    if (archivingId !== null) return;

    if (!window.confirm("Archive this product?")) {
      return;
    }

    setArchivingId(id);

    try {

      await catalog.archiveProduct(id);

      toast.success("Product archived successfully");

      setPage(0);

      setRevision((value) => value + 1);

    } catch (err) {

      toast.error(errorMessage(err));

    } finally {

      setArchivingId(null);

    }

  };


  // =====================================================
  // 5. TABLE HEADINGS
  // =====================================================

  const tableHeaders = [
    "Product",
    "Category",
    "Brand",
    "Price",
    "Status",
    "Actions",
  ];


  // =====================================================
  // 6. USER INTERFACE
  // =====================================================

  return (
    <div>

      {/* Page Heading */}

      <PageHeading
        title="Products"
        description={`${data.totalElements} products in catalog`}

        action={

          /* PRODUCT_CREATE Permission */

          <PermissionGuard permission="PRODUCT_CREATE">

            <Link
              to="/admin/products/new"
              className={`${primaryButton} flex items-center gap-2`}
            >

              <Plus size={18} />

              Add Product

            </Link>

          </PermissionGuard>

        }
      />


      <Panel>

        {/* ============================================= */}
        {/* PRODUCT FILTERS                               */}
        {/* ============================================= */}

        <div className="grid sm:grid-cols-2 xl:grid-cols-4 gap-3 mb-5">

          {/* Search */}

          <input
            type="search"
            aria-label="Search products"
            placeholder="Search products..."
            className={inputClass}
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
          />


          {/* Status Filter */}

          <select
            aria-label="Filter by status"
            className={inputClass}
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
            }}
          >

            <option value="">All Status</option>

            <option value="DRAFT">
              Draft
            </option>

            <option value="ACTIVE">
              Active
            </option>

            <option value="ARCHIVED">
              Archived
            </option>

          </select>


          {/* Category Filter */}

          <select
            aria-label="Filter by category"
            className={inputClass}
            value={categoryId}
            onChange={(e) => {
              setCategoryId(e.target.value);
              setPage(0);
            }}
          >

            <option value="">
              All Categories
            </option>

            {categories.map((category) => (

              <option
                key={category.id}
                value={category.id}
              >
                {category.name}
              </option>

            ))}

          </select>


          {/* Brand Filter */}

          <select
            aria-label="Filter by brand"
            className={inputClass}
            value={brandId}
            onChange={(e) => {
              setBrandId(e.target.value);
              setPage(0);
            }}
          >

            <option value="">
              All Brands
            </option>

            {brands.map((brand) => (

              <option
                key={brand.id}
                value={brand.id}
              >
                {brand.name}
              </option>

            ))}

          </select>

        </div>


        {/* ============================================= */}
        {/* LOADING STATE                                 */}
        {/* ============================================= */}

        {loading ? (

          <div className="flex flex-col items-center justify-center py-16">

            <div className="h-9 w-9 animate-spin rounded-full border-4 border-blue-100 border-t-blue-600" />

            <p className="mt-4 text-sm text-slate-500">
              Loading products...
            </p>

          </div>

        ) : error ? (

          /* Error State */

          <div className="py-12 text-center">

            <p className="text-red-600">
              {error}
            </p>

            <button
              type="button"
              className={`${secondaryButton} mt-4`}
              onClick={() =>
                setRevision((value) => value + 1)
              }
            >
              Try Again
            </button>

          </div>

        ) : (

          /* =========================================== */
          /* PRODUCT TABLE                               */
          /* =========================================== */

          <div className="overflow-x-auto">

            <table className="w-full text-left text-sm">

              <thead className="bg-slate-50">

                <tr>

                  {tableHeaders.map((label) => (

                    <th
                      key={label}
                      scope="col"
                      className="p-3 whitespace-nowrap font-semibold"
                    >
                      {label}
                    </th>

                  ))}

                </tr>

              </thead>


              <tbody>

                {data.content.map((product) => (

                  <tr
                    key={product.id}
                    className="border-b border-slate-100 hover:bg-slate-50 transition"
                  >

                    {/* Product Image and Name */}

                    <td className="p-3">

                      <div className="flex items-center gap-3">

                        {product.image_url ? (

                          <img
                            src={product.image_url}
                            alt={product.name}
                            loading="lazy"
                            className="w-12 h-12 rounded-lg object-cover"
                          />

                        ) : (

                          <div className="w-12 h-12 rounded-lg bg-slate-100 flex items-center justify-center">

                            <Package
                              size={24}
                              className="text-slate-400"
                            />

                          </div>

                        )}

                        <span className="font-medium">
                          {product.name}
                        </span>

                      </div>

                    </td>


                    {/* Category */}

                    <td className="p-3">
                      {product.category_name || "—"}
                    </td>


                    {/* Brand */}

                    <td className="p-3">
                      {product.brand_name || "—"}
                    </td>


                    {/* Price */}

                    <td className="p-3 whitespace-nowrap font-medium">

                      {product.price != null
                        ? money(product.price)
                        : "—"}

                    </td>


                    {/* Product Status */}

                    <td className="p-3">

                      <span
                        className={`inline-flex rounded-full px-3 py-1 text-xs font-medium ${
                          product.status === "ACTIVE"
                            ? "bg-green-100 text-green-700"
                            : product.status === "DRAFT"
                            ? "bg-amber-100 text-amber-700"
                            : "bg-slate-100 text-slate-600"
                        }`}
                      >

                        {product.status}

                      </span>

                    </td>


                    {/* ================================= */}
                    {/* PERMISSION-BASED ACTIONS          */}
                    {/* ================================= */}

                    <td className="p-3">

                      <div className="flex items-center gap-4">

                        {/* PRODUCT_UPDATE Permission */}

                        <PermissionGuard permission="PRODUCT_UPDATE">

                          <Link
                            aria-label="Edit product"
                            title="Edit product"
                            to={`/admin/products/${product.id}/edit`}
                            className="text-blue-600 hover:text-blue-800"
                          >

                            <Pencil size={18} />

                          </Link>

                        </PermissionGuard>


                        {/* PRODUCT_DELETE Permission */}

                        <PermissionGuard permission="PRODUCT_DELETE">

                          {product.status !== "ARCHIVED" && (

                            <button
                              type="button"
                              aria-label="Archive product"
                              title="Archive product"
                              disabled={archivingId !== null}
                              onClick={() => archive(product.id)}
                              className="text-red-600 hover:text-red-800 disabled:opacity-50 disabled:cursor-not-allowed"
                            >

                              <Archive
                                size={18}
                                className={
                                  archivingId === product.id
                                    ? "animate-pulse"
                                    : ""
                                }
                              />

                            </button>

                          )}

                        </PermissionGuard>

                      </div>

                    </td>

                  </tr>

                ))}

              </tbody>

            </table>


            {/* Empty State */}

            {data.content.length === 0 && (

              <div className="flex flex-col items-center justify-center py-16">

                <Package
                  size={48}
                  className="text-slate-300"
                />

                <h3 className="mt-4 font-semibold text-slate-700">
                  No products found
                </h3>

                <p className="mt-2 text-sm text-slate-500">
                  Try changing your search or filters.
                </p>

              </div>

            )}

          </div>

        )}


        {/* ============================================= */}
        {/* PAGINATION                                    */}
        {/* ============================================= */}

        {!loading && !error && data.totalPages > 0 && (

          <div className="flex items-center justify-between mt-5 gap-3">

            <button
              type="button"
              className={secondaryButton}
              disabled={page === 0}
              onClick={() =>
                setPage((previous) => previous - 1)
              }
            >

              Previous

            </button>


            <span className="text-sm text-slate-600">

              Page {page + 1} of {data.totalPages}

            </span>


            <button
              type="button"
              className={secondaryButton}
              disabled={page + 1 >= data.totalPages}
              onClick={() =>
                setPage((previous) => previous + 1)
              }
            >

              Next

            </button>

          </div>

        )}

      </Panel>

    </div>
  );
}
