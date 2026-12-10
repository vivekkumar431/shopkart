import { useEffect, useState } from "react";
import { Link } from "react-router-dom";

import { advancedService } from "../../services/advancedService";


// =====================================================
// 1. HOME BANNERS COMPONENT
// =====================================================

export default function HomeBanners() {

    const [banners, setBanners] = useState([]);
    const [index, setIndex] = useState(0);


    // =================================================
    // 2. LOAD PUBLIC BANNERS
    // =================================================

    useEffect(() => {

        let active = true;

        advancedService.publicBanners()
            .then((data) => {

                if (active) {
                    setBanners(
                        Array.isArray(data) ? data : []
                    );
                }

            })
            .catch(() => {});

        return () => {
            active = false;
        };

    }, []);


    // =================================================
    // 3. EMPTY BANNER CHECK
    // =================================================

    if (!banners.length) {
        return null;
    }

    const banner = banners[index] ?? banners[0];


    // =================================================
    // 4. RENDER HOME BANNER
    // =================================================

    return (

        <section className="relative overflow-hidden rounded-2xl bg-slate-900">

            {/* BANNER IMAGE */}

            <img
                src={banner.image_url}
                alt=""
                className="h-72 w-full object-cover md:h-[440px]"
            />


            {/* GRADIENT OVERLAY */}

            <div className="absolute inset-0 bg-linear-to-r from-black/75 to-transparent" />


            {/* BANNER CONTENT */}

            <div className="absolute inset-0 flex flex-col justify-center p-6 text-white md:p-14">

                {/* BANNER TITLE */}

                <h1 className="max-w-xl text-3xl font-bold md:text-5xl">
                    {banner.title}
                </h1>


                {/* BANNER SUBTITLE */}

                <p className="mt-4 max-w-md">
                    {banner.subtitle}
                </p>


                {/* SHOP NOW BUTTON */}

                {banner.target_url && (

                    <Link
                        to={banner.target_url}
                        className="mt-6 w-fit rounded-lg bg-blue-600 px-6 py-3 font-medium"
                    >
                        {banner.button_text || "Shop Now"}
                    </Link>

                )}

            </div>


            {/* BANNER NAVIGATION DOTS */}

            <div className="absolute bottom-4 left-0 right-0 flex justify-center gap-2">

                {banners.map((item, i) => (

                    <button
                        key={item.id}
                        type="button"
                        aria-label={`Show banner ${i + 1}`}
                        aria-pressed={index === i}
                        onClick={() => setIndex(i)}
                        className={`h-3 w-3 rounded-full ${
                            index === i
                                ? "bg-white"
                                : "bg-white/40"
                        }`}
                    />

                ))}

            </div>

        </section>

    );
}