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
        var data = {};\n        if (text) { try { data = JSON.parse(text); } catch (parseError) { data = { error: text }; } }
        if (!response.ok) throw new Error(data.error || data.message || ('Request failed: ' + response.status));
        return data;
      });
    });
  }
  function loadScript(src, globalName) {
    return new Promise(function (resolve, reject) {
      if (window[globalName]) return resolve();
      var script = document.createElement('script');
      script.src = src; script.onload = resolve;
      script.onerror = function () { reject(new Error('Unable to load tracking library')); };
      document.head.appendChild(script);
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
    hasToken: function () { return !!token(); },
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
    createOrderFromCart: function (cart, deliveryAddress, couponCode) {
      return api.menu().then(function (menuItems) {
        var rows = Object.keys(cart).map(function (name) {
          var item = menuItems.find(function (entry) { return entry.name === name; });
          if (!item) throw new Error('Menu item is missing from the database: ' + name);
          return { menuItemId: item.id, quantity: Number(cart[name]) };
        });
        return api.createOrder({ deliveryAddress: deliveryAddress, couponCode: couponCode || null, items: rows });
      });
    },
    createOrder: function (order) {
      return request('/orders', { method: 'POST', body: JSON.stringify(order) });
    },
    myOrders: function () { return request('/orders/my'); },
    getOrder: function (orderCode) { return request('/orders/' + encodeURIComponent(orderCode)); },
    updateOrderStatus: function (orderCode, status) {
      return request('/orders/' + encodeURIComponent(orderCode) + '/status', {
        method: 'PATCH', body: JSON.stringify({ status: status })
      });
    },
    assignDeliveryPartner: function (orderCode, deliveryEmail) {
      return request('/orders/' + encodeURIComponent(orderCode) + '/assign', {
        method: 'PATCH', body: JSON.stringify({ deliveryEmail: deliveryEmail })
      });
    },
    updateDeliveryLocation: function (orderCode, latitude, longitude) {
      return request('/orders/' + encodeURIComponent(orderCode) + '/location', {
        method: 'PATCH', body: JSON.stringify({ latitude: latitude, longitude: longitude })
      });
    },
    subscribeOrder: function (orderCode, callback) {
      var wsRoot = API_BASE.substring(0, API_BASE.lastIndexOf('/api')) + '/ws';
      return Promise.all([
        loadScript('https://cdn.jsdelivr.net/npm/sockjs-client@1.6.1/dist/sockjs.min.js', 'SockJS'),
        loadScript('https://cdn.jsdelivr.net/npm/stompjs@2.3.3/lib/stomp.min.js', 'Stomp')
      ]).then(function () {
        return new Promise(function (resolve, reject) {
          var client = window.Stomp.over(new window.SockJS(wsRoot));
          client.connect({ Authorization: 'Bearer ' + token() }, function () {
            var subscription = client.subscribe('/topic/orders/' + orderCode, function (message) {
              try { callback(JSON.parse(message.body)); } catch (ignore) {}
            });
            resolve({ disconnect: function () { try { subscription.unsubscribe(); client.disconnect(); } catch (ignore) {} } });
          }, reject);
        });
      });
    },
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
