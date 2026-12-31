(function (window) {
  'use strict';
  var API_BASE = window.FOODIEHUB_API_BASE || new URL('api/', document.baseURI).toString().replace(/\/$/, '');
  var TOKEN_KEY = 'foodiehub.api.token';

  function token() { return window.sessionStorage.getItem(TOKEN_KEY); }
  function setToken(value) {
    if (value) window.sessionStorage.setItem(TOKEN_KEY, value);
    else window.sessionStorage.removeItem(TOKEN_KEY);
  }
  function request(path, options) {
    options = options || {};
    var headers = options.headers || {};
    headers['Accept'] = 'application/json';
    if (options.body && !headers['Content-Type']) headers['Content-Type'] = 'application/json';
    if (token()) headers['Authorization'] = 'Bearer ' + token();
    options.headers = headers;
    return fetch(API_BASE + path, options).then(function (response) {
      return response.text().then(function (text) {
        var data = text ? JSON.parse(text) : {};
        if (!response.ok) throw new Error(data.error || data.message || ('Request failed: ' + response.status));
        return data;
      });
    });
  }
  function loadRazorpay() {
    return new Promise(function (resolve, reject) {
      if (window.Razorpay) return resolve();
      var script = document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.onload = resolve;
      script.onerror = function () { reject(new Error('Unable to load Razorpay Checkout')); };
      document.head.appendChild(script);
    });
  }

  var api = {
    setToken: setToken,
    logout: function () { setToken(null); },
    register: function (details) {
      return request('/auth/register', { method: 'POST', body: JSON.stringify(details) })
        .then(function (result) { setToken(result.token); return result; });
    },
    login: function (details) {
      return request('/auth/login', { method: 'POST', body: JSON.stringify(details) })
        .then(function (result) { setToken(result.token); return result; });
    },
    me: function () { return request('/auth/me'); },
    menu: function () { return request('/menu'); },
    createOrder: function (order) {
      return request('/orders', { method: 'POST', body: JSON.stringify(order) });
    },
    myOrders: function () { return request('/orders/my'); },
    getOrder: function (orderCode) { return request('/orders/' + encodeURIComponent(orderCode)); },
    createRazorpayOrder: function (orderCode) {
      return request('/payments/razorpay/order', {
        method: 'POST', body: JSON.stringify({ orderCode: orderCode })
      });
    },
    verifyRazorpayPayment: function (orderCode, payment) {
      return request('/payments/razorpay/verify', {
        method: 'POST',
        body: JSON.stringify({
          orderCode: orderCode,
          razorpayOrderId: payment.razorpay_order_id,
          razorpayPaymentId: payment.razorpay_payment_id,
          razorpaySignature: payment.razorpay_signature
        })
      });
    },
    pay: function (orderCode, customer) {
      return Promise.all([loadRazorpay(), api.createRazorpayOrder(orderCode)]).then(function (results) {
        var gateway = results[1];
        return new Promise(function (resolve, reject) {
          var checkout = new window.Razorpay({
            key: gateway.keyId,
            amount: gateway.amount,
            currency: gateway.currency,
            name: 'FoodieHub',
            description: 'Order ' + orderCode,
            order_id: gateway.razorpayOrderId,
            prefill: customer || {},
            handler: function (payment) {
              api.verifyRazorpayPayment(orderCode, payment).then(resolve).catch(reject);
            },
            modal: { ondismiss: function () { reject(new Error('Payment window closed')); } }
          });
          checkout.on('payment.failed', function (event) {
            reject(new Error(event.error && event.error.description ? event.error.description : 'Payment failed'));
          });
          checkout.open();
        });
      });
    }
  };
  window.FoodieHubApi = api;
})(window);
