import { useEffect, useState } from "react";
import { useSelector } from "react-redux";
import toast from "react-hot-toast";

import { advancedService } from "../../services/advancedService";

import {
    Panel,
    PageHeading,
    Field,
    inputClass,
    primaryButton,
    secondaryButton,
} from "./AdminUI";


// =====================================================
// 1. BANNER FIELDS
// =====================================================

const bannerFields = [
    ["title", "Banner Title", "text"],
    ["subtitle", "Subtitle", "text"],
    ["imageUrl", "Cloudinary Image URL", "url"],
    ["targetUrl", "Target URL", "text"],
    ["buttonText", "Button Text", "text"],
    ["displayOrder", "Display Order", "number"],
    ["startsAt", "Start Date", "datetime-local"],
    ["endsAt", "End Date", "datetime-local"],
];


// =====================================================
// 2. CMS PAGE FIELDS
// =====================================================

const pageFields = [
    ["title", "Page Title", "text"],
    ["slug", "Page Slug", "text"],
    ["content", "Page Content", "textarea"],
    ["metaTitle", "SEO Title", "text"],
    ["metaDescription", "SEO Description", "textarea"],
];


// =====================================================
// 3. DEFAULT BANNER VALUES
// =====================================================

const emptyBanner = {
    title: "",
    subtitle: "",
    imageUrl: "",
    targetUrl: "/products",
    buttonText: "Shop Now",
    displayOrder: 0,
    startsAt: "",
    endsAt: "",
    active: true,
};


// =====================================================
// 4. DEFAULT CMS PAGE VALUES
// =====================================================

const emptyPage = {
    title: "",
    slug: "",
    content: "",
    metaTitle: "",
    metaDescription: "",
    published: false,
};


// =====================================================
// 5. CONTENT MANAGER COMPONENT
// =====================================================

export default function ContentManager({ banner = false }) {

    const empty = banner ? emptyBanner : emptyPage;

    const fields = banner ? bannerFields : pageFields;

    const flag = banner ? "active" : "published";

    const [rows, setRows] = useState([]);
    const [form, setForm] = useState(empty);
    const [editing, setEditing] = useState(null);
    const [busy, setBusy] = useState(false);

    const canManage = useSelector((state) =>
        (state.admin?.permissions ?? []).includes(
            banner ? "BANNER_MANAGE" : "CMS_MANAGE"
        )
    );


    // =================================================
    // 6. LOAD CONTENT
    // =================================================

    async function load() {
        try {

            setRows(
                banner
                    ? await advancedService.banners()
                    : await advancedService.cmsPages()
            );

        } catch {

            toast.error("Unable to load content");

        }
    }


    // =================================================
    // 7. INITIAL DATA LOADING
    // =================================================

    useEffect(() => {
        load();
    }, [banner]);


    // =================================================
    // 8. EDIT CONTENT
    // =================================================

    function edit(row) {

        setEditing(row.id);

        const values = {};

        for (const key of Object.keys(empty)) {

            const snake = key.replace(
                /[A-Z]/g,
                (letter) => "_" + letter.toLowerCase()
            );

            values[key] = row[snake] ?? empty[key];

            if (["startsAt", "endsAt"].includes(key)) {

                values[key] = String(values[key])
                    .replace(" ", "T")
                    .slice(0, 16);
            }
        }

        values[flag] = Boolean(row[flag]);

        setForm(values);
    }


    // =================================================
    // 9. SAVE CONTENT
    // =================================================

    async function save(event) {

        event.preventDefault();

        setBusy(true);

        try {

            if (banner) {

                await advancedService.saveBanner(editing, {
                    ...form,
                    displayOrder: Number(form.displayOrder),
                    startsAt: form.startsAt || null,
                    endsAt: form.endsAt || null,
                });

            } else {

                await advancedService.savePage(editing, form);

            }

            toast.success("Content saved");

            setEditing(null);
            setForm(empty);

            await load();

        } catch {

            toast.error("Unable to save content");

        } finally {

            setBusy(false);

        }
    }


    // =================================================
    // 10. RENDER COMPONENT
    // =================================================

    return (
        <>
            <PageHeading
                title={banner ? "Banner Management" : "CMS Pages"}
                subtitle="Manage customer website content"
            />


            {/* CONTENT FORM */}

            {canManage && (

                <Panel
                    title={editing ? "Edit Content" : "Create Content"}
                >

                    <form
                        onSubmit={save}
                        className="grid gap-4 md:grid-cols-2"
                    >

                        {fields.map(([key, label, type]) => (

                            <Field key={key} label={label}>

                                {type === "textarea" ? (

                                    <textarea
                                        rows={key === "content" ? 8 : 3}
                                        className={inputClass}
                                        value={form[key]}
                                        onChange={(e) =>
                                            setForm({
                                                ...form,
                                                [key]: e.target.value,
                                            })
                                        }
                                    />

                                ) : (

                                    <input
                                        type={type}
                                        required={[
                                            "title",
                                            "slug",
                                            "imageUrl",
                                        ].includes(key)}
                                        className={inputClass}
                                        value={form[key]}
                                        onChange={(e) =>
                                            setForm({
                                                ...form,
                                                [key]: e.target.value,
                                            })
                                        }
                                    />

                                )}

                            </Field>

                        ))}


                        {/* ACTIVE / PUBLISHED CHECKBOX */}

                        <label className="flex items-center gap-2">

                            <input
                                type="checkbox"
                                checked={form[flag]}
                                onChange={(e) =>
                                    setForm({
                                        ...form,
                                        [flag]: e.target.checked,
                                    })
                                }
                            />

                            {banner
                                ? "Active Banner"
                                : "Published Page"}

                        </label>


                        {/* FORM BUTTONS */}

                        <div className="flex gap-2">

                            <button
                                type="submit"
                                disabled={busy}
                                className={primaryButton}
                            >
                                Save
                            </button>

                            <button
                                type="button"
                                className={secondaryButton}
                                onClick={() => {
                                    setEditing(null);
                                    setForm(empty);
                                }}
                            >
                                Reset
                            </button>

                        </div>

                    </form>

                </Panel>

            )}


            {/* CONTENT LIST */}

            <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-3">

                {rows.map((row) => (

                    <Panel key={row.id}>

                        {/* BANNER IMAGE */}

                        {banner && (

                            <img
                                src={row.image_url}
                                alt={row.title}
                                className="mb-4 h-40 w-full rounded-lg object-cover"
                            />

                        )}


                        {/* CONTENT TITLE */}

                        <h3 className="font-semibold">
                            {row.title}
                        </h3>


                        {/* CONTENT STATUS */}

                        <p className="mt-2 text-sm text-slate-500">

                            {row[flag]
                                ? "Active / Published"
                                : "Draft / Disabled"}

                        </p>


                        {/* EDIT BUTTON */}

                        {canManage && (

                            <button
                                type="button"
                                className="mt-4 text-sm font-medium text-blue-600"
                                onClick={() => edit(row)}
                            >
                                Edit
                            </button>

                        )}

                    </Panel>

                ))}

            </div>

        </>
    );
}