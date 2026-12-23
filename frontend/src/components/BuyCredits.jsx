import { useEffect, useState } from "react";
import api from "../api/axios";
import { useAuth } from "../context/AuthContext";

const loadRazorpay = () =>
  new Promise((resolve) => {
    if (window.Razorpay) return resolve(true);
    const script = document.createElement("script");
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });

export default function BuyCredits({ onSuccess }) {
  const { user } = useAuth();
  const [packs, setPacks] = useState([]);
  const [busy, setBusy] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    api
      .get("/payments/packs")
      .then((res) => setPacks(res.data))
      .catch(() => setError("Could not load credit packs"));
  }, []);

  const buy = async (pack) => {
    setError("");
    setMessage("");
    setBusy(pack.id);
    try {
      if (!(await loadRazorpay())) throw new Error("Could not load the payment window");

      const { data: order } = await api.post("/payments/orders", { packId: pack.id });

      const rzp = new window.Razorpay({
        key: order.keyId,
        amount: order.amountPaise,
        currency: order.currency,
        order_id: order.orderId,
        name: "Interview Sathi",
        description: `${order.packLabel} credits`,
        prefill: { name: user.userName },
        theme: { color: "#4f46e5" },
        handler: async (response) => {
          try {
            await api.post("/payments/verify", {
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            setMessage("Payment successful! Credits added 🎉");
            onSuccess();
          } catch (err) {
            setError(
              err.response?.data?.message ||
                "We could not confirm your payment. If money was deducted, please contact support."
            );
          } finally {
            setBusy("");
          }
        },
        modal: { ondismiss: () => setBusy("") },
      });

      rzp.on("payment.failed", () => {
        setError("Payment failed. You can try again.");
        setBusy("");
      });
      rzp.open();
    } catch (err) {
      setError(err.response?.data?.message || err.message || "Could not start the payment");
      setBusy("");
    }
  };

  return (
    <>
      <h3>💳 Buy Credits</h3>
      {message && <div className="success-msg">{message}</div>}
      {error && <div className="error-msg">{error}</div>}

      <div className="packs-grid">
        {packs.map((p) => (
          <div key={p.id} className="pack-card">
            <div className="credits">{p.credits}</div>
            <div className="price">₹{p.amountPaise / 100}</div>
            <button
              className="btn-primary btn-sm"
              disabled={busy !== ""}
              onClick={() => buy(p)}
            >
              {busy === p.id ? "Opening..." : "Buy"}
            </button>
          </div>
        ))}
      </div>
    </>
  );
}