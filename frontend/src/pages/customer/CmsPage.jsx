import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";

import { advancedService } from "../../services/advancedService";


// =====================================================
// 1. CMS PAGE COMPONENT
// =====================================================

export default function CmsPage() {

    const { slug } = useParams();

    const [page, setPage] = useState(null);
    const [loading, setLoading] = useState(true);


    // =================================================
    // 2. LOAD CMS PAGE
    // =================================================

    useEffect(() => {

        let active = true;

        setLoading(true);
        setPage(null);

        advancedService.publicPage(slug)
            .then((data) => {

                if (active) {
                    setPage(data);
                }

            })
            .catch(() => {

                if (active) {
                    setPage(null);
                }

            })
            .finally(() => {

                if (active) {
                    setLoading(false);
                }

            });

        return () => {
            active = false;
        };

    }, [slug]);


    // =================================================
    // 3. UPDATE DOCUMENT TITLE (SEO)
    // =================================================

    useEffect(() => {

        if (!page) return;

        const previous = document.title;

        document.title =
            page.meta_title || `${page.title} | ShopKart`;

        return () => {
            document.title = previous;
        };

    }, [page]);


    // =================================================
    // 4. LOADING STATE
    // =================================================

    if (loading) {

        return (
            <p className="p-8">
                Loading...
            </p>
        );
    }


    // =================================================
    // 5. PAGE NOT AVAILABLE
    // =================================================

    if (!page) {

        return (
            <p className="p-8">
                Page unavailable.
            </p>
        );
    }


    // =================================================
    // 6. RENDER CMS PAGE
    // =================================================

    return (

        <article className="mx-auto max-w-4xl px-5 py-12">

            {/* PAGE TITLE */}

            <h1 className="mb-6 text-3xl font-bold">
                {page.title}
            </h1>


            {/* PAGE CONTENT */}

            <div className="whitespace-pre-wrap leading-8 text-slate-700">
                {page.content}
            </div>

        </article>

    );
}