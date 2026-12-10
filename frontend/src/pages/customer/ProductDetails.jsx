import { useEffect, useState } from "react";
import { useParams, Link } from "react-router-dom";

import { ShoppingCart, Heart, PackageCheck } from "lucide-react";

import { productService } from "../../services/productService";

import {
  formatPrice,
  calculateDiscount,
  getErrorMessage,
} from "../../utils/formatters";

import ImageGallery from "../../components/customer/ImageGallery";

import VariantSelector from "../../components/customer/VariantSelector";

import QuantitySelector from "../../components/customer/QuantitySelector";

import ProductGrid from "../../components/customer/ProductGrid";

import Loader from "../../components/common/Loader";
import ErrorState from "../../components/common/ErrorState";
import { useDispatch, useSelector } from "react-redux";
import { useNavigate } from "react-router-dom";
import toast from "react-hot-toast";

import { changeCart } from "../../features/cart/cartSlice";

import { changeWishlist } from "../../features/wishlist/wishlistSlice";

export default function ProductDetails() {
  const { id } = useParams();

  const [data, setData] = useState(null);

  const [selected, setSelected] = useState(null);

  const [quantity, setQuantity] = useState(1);

  const [related, setRelated] = useState([]);

  const [loading, setLoading] = useState(true);

  const [error, setError] = useState(null);

  const [retry, setRetry] = useState(0);
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const user = useSelector((state) => state.auth.user);

  const authenticated = useSelector((state) => state.auth.isAuthenticated);

  const cartLoading = useSelector((state) => state.cart.loading);

  const wishlistLoading = useSelector((state) => state.wishlist.loading);

  const wishlistItems = useSelector((state) => state.wishlist.items);

  useEffect(() => {
    const controller = new AbortController();

    const load = async () => {
      setLoading(true);
      setError(null);
      setData(null);
      setRelated([]);
      setSelected(null);
      setQuantity(1);

      try {
        const result = await productService.getProduct(id, controller.signal);

        if (controller.signal.aborted) return;

        setData(result);

        const firstVariant =
          result.variants.find((variant) => variant.available_stock > 0) ||
          result.variants[0] ||
          null;

        setSelected(firstVariant);

        setLoading(false);

        try {
          const products = await productService.getProducts(
            {
              categoryId: result.product.category_id,
              page: 0,
              size: 5,
            },
            controller.signal,
          );

          if (!controller.signal.aborted) {
            setRelated(
              products.content
                .filter((product) => String(product.id) !== id)
                .slice(0, 4),
            );
          }
        } catch {
          // Related products are optional.
        }
      } catch (error) {
        if (!controller.signal.aborted) {
          setError(getErrorMessage(error));
          setLoading(false);
        }
      }
    };

    load();

    return () => controller.abort();
  }, [id, retry]);

  const changeVariant = (variant) => {
    setSelected(variant);

    setQuantity(1);
  };

  if (loading) {
    return <Loader message="Loading product details..." />;
  }

  if (error) {
    return (
      <ErrorState
        message={error}
        onRetry={() => setRetry((value) => value + 1)}
      />
    );
  }

  if (!data) return null;

  const { product, images, variants } = data;

  const stock = Number(selected?.available_stock || 0);
  const saved = wishlistItems.some((item) => Number(item.id) === Number(id));

  const addToCart = async () => {
    if (!selected || stock < quantity) return;

    try {
      await dispatch(
        changeCart({
          type: "add",
          variantId: Number(selected.id),
          quantity,
        }),
      ).unwrap();

      toast.success("Product added to cart");
    } catch (error) {
      toast.error(typeof error === "string" ? error : "Unable to add product");
    }
  };

  const toggleWishlist = async () => {
    if (!authenticated) {
      navigate("/login");
      return;
    }

    if (!user?.roles?.includes("ROLE_CUSTOMER")) {
      toast.error("Customer account required");
      return;
    }

    try {
      await dispatch(
        changeWishlist({
          productId: Number(id),
          remove: saved,
        }),
      ).unwrap();

      toast.success(saved ? "Removed from wishlist" : "Added to wishlist");
    } catch (error) {
      toast.error(String(error));
    }
  };

  const discount = calculateDiscount(
    selected?.mrp,

    selected?.selling_price,
  );

  return (
    <div className="page-container py-8">
      <div
        className="flex flex-wrap items-center
        gap-2 text-sm text-slate-500 mb-8"
      >
        <Link to="/">Home</Link>

        <span>/</span>

        <Link to="/products">Products</Link>

        <span>/</span>

        <Link to={`/products?categoryId=${product.category_id}`}>
          {product.category_name}
        </Link>

        <span>/</span>

        <span className="text-slate-900">{product.name}</span>
      </div>

      <div className="grid lg:grid-cols-2 gap-10">
        <ImageGallery key={id} images={images} name={product.name} />

        <section className="space-y-6">
          <p className="text-blue-600 font-semibold">{product.brand_name}</p>

          <h1 className="text-3xl md:text-4xl font-bold">{product.name}</h1>

          <div className="flex flex-wrap items-center gap-4">
            <span className="text-3xl font-bold">
              {formatPrice(selected?.selling_price)}
            </span>

            {discount > 0 && (
              <>
                <span
                  className="text-slate-400
                  line-through text-lg"
                >
                  {formatPrice(selected.mrp)}
                </span>

                <span className="text-green-700 font-bold">
                  {discount}% OFF
                </span>
              </>
            )}
          </div>

          <p className="text-sm text-slate-500">
            SKU: {selected?.sku || "Unavailable"}
          </p>

          <p
            className="text-slate-600 leading-7
            whitespace-pre-line"
          >
            {product.description}
          </p>

          <div className="border-y border-slate-200 py-6">
            <VariantSelector
              variants={variants}
              selected={selected}
              onChange={changeVariant}
            />
          </div>

          <div className="flex items-center gap-2">
            <PackageCheck
              size={20}
              className={stock > 0 ? "text-green-600" : "text-red-600"}
            />

            <span className={stock > 0 ? "text-green-700" : "text-red-600"}>
              {stock > 0 ? `${stock} units available` : "Out of stock"}
            </span>
          </div>

          <div>
            <h3 className="font-semibold mb-3">Quantity</h3>

            <QuantitySelector
              quantity={stock > 0 ? quantity : 0}
              max={stock}
              onChange={setQuantity}
            />
          </div>

          <div
            className="bg-slate-50
            rounded-lg p-4"
          >
            <div className="flex justify-between">
              <span>Subtotal</span>

              <strong>
                {formatPrice(
                  Number(selected?.selling_price || 0) *
                    (stock > 0 ? quantity : 0),
                )}
              </strong>
            </div>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              disabled={!selected || stock === 0 || cartLoading}
              onClick={addToCart}
              className="btn-primary flex-1 flex
      items-center justify-center gap-3"
            >
              <ShoppingCart size={20} />

              {cartLoading ? "Please wait..." : "Add to Cart"}
            </button>

            <button
              disabled={wishlistLoading}
              onClick={toggleWishlist}
              aria-label="Toggle wishlist"
              aria-pressed={saved}
              className="btn-outline"
            >
              <Heart
                size={22}
                className={saved ? "fill-red-500 text-red-500" : ""}
              />
            </button>
          </div>

        </section>
      </div>

      {related.length > 0 && (
        <section className="mt-16">
          <h2 className="section-title mb-8">Related Products</h2>

          <ProductGrid products={related} />
        </section>
      )}
    </div>
  );
}
