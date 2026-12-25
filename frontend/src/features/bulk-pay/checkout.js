// Razorpay's own checkout window, loaded only when a customer chooses to pay online (needs internet).
let checkoutLoading = null;
export function loadCheckout() {
  if (window.Razorpay) return Promise.resolve(true);
  if (!checkoutLoading) {
    checkoutLoading = new Promise((resolve) => {
      const s = document.createElement('script');
      s.src = 'https://checkout.razorpay.com/v1/checkout.js';
      s.onload = () => resolve(true);
      s.onerror = () => { checkoutLoading = null; resolve(false); };
      document.head.appendChild(s);
    });
  }
  return checkoutLoading;
}
