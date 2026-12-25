import crypto from "node:crypto";

const [orderId, amount] = process.argv.slice(2);
const secret = process.env.RAZORPAY_WEBHOOK_SECRET;
if (!orderId || !amount || !secret) {
  console.log("Usage: node send-webhook.mjs <order_id> <amount_paise>  (set RAZORPAY_WEBHOOK_SECRET first)");
  process.exit(1);
}

const body = JSON.stringify({
  event: "order.paid",
  payload: {
    order: { entity: { id: orderId, amount_paid: Number(amount) } },
    payment: { entity: { id: "pay_local_test_1", order_id: orderId } },
  },
});
const signature = process.argv[4] ?? crypto.createHmac("sha256", secret).update(body).digest("hex");

const res = await fetch("http://localhost:8080/api/payments/webhook", {
  method: "POST",
  headers: { "Content-Type": "application/json", "X-Razorpay-Signature": signature },
  body,
});
console.log(res.status, await res.text());