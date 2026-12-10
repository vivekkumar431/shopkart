
import { useCallback, useEffect, useState } from "react";
import toast from "react-hot-toast";

import { advancedService } from "../../services/advancedService";

import {
  Panel,
  Field,
  PageHeading,
  inputClass,
  primaryButton,
  secondaryButton,
  Status,
} from "../../components/admin/AdminUI";

const initialForm = {
  subject: "",
  category: "OTHER",
  orderId: "",
  message: "",
};

export default function Support({ admin = false }) {
  const [tickets, setTickets] = useState([]);
  const [selected, setSelected] = useState(null);
  const [form, setForm] = useState(initialForm);
  const [reply, setReply] = useState("");
  const [busy, setBusy] = useState(false);

  // Load support tickets
  const load = useCallback(async () => {
    try {
      const data = await advancedService.tickets(admin);
      setTickets(data);
    } catch {
      toast.error("Unable to load tickets");
    }
  }, [admin]);

  useEffect(() => {
    load();
  }, [load]);

  // Open selected ticket
  async function open(id) {
    try {
      const data = await advancedService.ticket(id, admin);
      setSelected(data);
    } catch {
      toast.error("Unable to open ticket");
    }
  }

  // Create support ticket
  async function create(event) {
    event.preventDefault();
    setBusy(true);

    try {
      const result = await advancedService.createTicket({
        ...form,
        orderId: form.orderId
          ? Number(form.orderId)
          : null,
      });

      setForm(initialForm);

      toast.success("Support ticket created");

      await load();
      await open(result.id);
    } catch {
      toast.error("Unable to create ticket");
    } finally {
      setBusy(false);
    }
  }

  // Send reply
  async function sendReply(event) {
    event.preventDefault();

    if (!selected?.ticket?.id || !reply.trim()) return;

    setBusy(true);

    try {
      await advancedService.replyTicket(
        selected.ticket.id,
        reply,
        admin
      );

      setReply("");

      await open(selected.ticket.id);
      await load();
    } catch {
      toast.error("Unable to send reply");
    } finally {
      setBusy(false);
    }
  }

  // Close support ticket
  async function closeTicket() {
    if (!selected?.ticket?.id) return;

    if (!window.confirm("Close this ticket?")) return;

    setBusy(true);

    try {
      await advancedService.closeTicket(
        selected.ticket.id
      );

      await open(selected.ticket.id);
      await load();
    } catch {
      toast.error("Unable to close ticket");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="mx-auto max-w-7xl p-4">

      {/* Page Heading */}
      <PageHeading
        title={
          admin
            ? "Support Management"
            : "Customer Support"
        }
        subtitle="Manage support requests and conversations"
      />

      {/* Create Support Ticket - Customer Only */}
      {!admin && (
        <Panel title="Create Support Ticket">
          <form
            onSubmit={create}
            className="grid gap-4 md:grid-cols-2"
          >

            {/* Subject */}
            <Field label="Subject">
              <input
                type="text"
                required
                className={inputClass}
                value={form.subject}
                onChange={(e) =>
                  setForm({
                    ...form,
                    subject: e.target.value,
                  })
                }
              />
            </Field>

            {/* Category */}
            <Field label="Category">
              <select
                className={inputClass}
                value={form.category}
                onChange={(e) =>
                  setForm({
                    ...form,
                    category: e.target.value,
                  })
                }
              >
                {[
                  "ORDER",
                  "PAYMENT",
                  "REFUND",
                  "DELIVERY",
                  "OTHER",
                ].map((item) => (
                  <option key={item} value={item}>
                    {item}
                  </option>
                ))}
              </select>
            </Field>

            {/* Order ID */}
            <Field label="Order ID (Optional)">
              <input
                type="number"
                min="1"
                className={inputClass}
                value={form.orderId}
                onChange={(e) =>
                  setForm({
                    ...form,
                    orderId: e.target.value,
                  })
                }
              />
            </Field>

            {/* Issue Description */}
            <Field label="Describe your issue">
              <textarea
                required
                rows={4}
                className={inputClass}
                value={form.message}
                onChange={(e) =>
                  setForm({
                    ...form,
                    message: e.target.value,
                  })
                }
              />
            </Field>

            {/* Submit Button */}
            <button
              type="submit"
              disabled={busy}
              className={primaryButton}
            >
              Submit Ticket
            </button>
          </form>
        </Panel>
      )}

      {/* Support Tickets and Conversation */}
      <div className="mt-6 grid gap-5 lg:grid-cols-3">

        {/* Support Tickets List */}
        <Panel title="Support Tickets">
          {tickets.map((ticket) => (
            <button
              type="button"
              key={ticket.id}
              onClick={() => open(ticket.id)}
              className="mb-3 w-full rounded-lg border p-3 text-left hover:bg-slate-50"
            >
              <p className="text-xs text-slate-500">
                Ticket #{ticket.id}
              </p>

              <h3 className="my-2 font-medium">
                {ticket.subject}
              </h3>

              <Status value={ticket.status} />
            </button>
          ))}

          {!tickets.length && (
            <p>No tickets available.</p>
          )}
        </Panel>

        {/* Conversation Section */}
        <div className="lg:col-span-2">
          <Panel
            title={
              selected?.ticket?.subject || "Conversation"
            }
          >

            {/* No Ticket Selected */}
            {!selected && (
              <p>Select a support ticket.</p>
            )}

            {/* Selected Ticket */}
            {selected && (
              <>
                {/* Ticket Status */}
                <div className="mb-4 flex justify-between">
                  <Status value={selected.ticket.status} />

                  {admin &&
                    selected.ticket.status !== "CLOSED" && (
                      <button
                        type="button"
                        disabled={busy}
                        className={secondaryButton}
                        onClick={closeTicket}
                      >
                        Close Ticket
                      </button>
                    )}
                </div>

                {/* Conversation Messages */}
                <div className="max-h-96 space-y-3 overflow-y-auto">
                  {selected.messages.map((message) => (
                    <div
                      key={message.id}
                      className="rounded-lg bg-slate-100 p-4"
                    >
                      <p className="text-sm font-semibold">
                        {message.sender_name}
                      </p>

                      <p className="mt-2 whitespace-pre-wrap text-sm">
                        {message.message}
                      </p>

                      <p className="mt-2 text-xs text-slate-500">
                        {message.created_at}
                      </p>
                    </div>
                  ))}
                </div>

                {/* Reply Form */}
                {selected.ticket.status !== "CLOSED" && (
                  <form
                    onSubmit={sendReply}
                    className="mt-5 space-y-3"
                  >
                    <textarea
                      required
                      rows={3}
                      className={inputClass}
                      placeholder="Write your reply..."
                      value={reply}
                      onChange={(e) =>
                        setReply(e.target.value)
                      }
                    />

                    <button
                      type="submit"
                      disabled={busy}
                      className={primaryButton}
                    >
                      Send Reply
                    </button>
                  </form>
                )}
              </>
            )}
          </Panel>
        </div>
      </div>
    </div>
  );
}
