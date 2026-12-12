// =====================================================================
//  Canteen Food Ordering System - frontend (plain JavaScript)
//  This page is served by the same Spring Boot app, so we call the
//  REST APIs with relative URLs such as "/foods" (no port needed).
// =====================================================================

const RUPEE = "\u20B9";

// Data we keep in memory
let allFoods = [];        // every food (for the menu table)
let availableFoods = [];  // only available foods (for the order form)
let currentUser = null;   // name, email and role of the logged-in user

function isAdmin() {
    return currentUser !== null && currentUser.role === "ADMIN";
}

// ---------------------------------------------------------------------
//  Helper functions
// ---------------------------------------------------------------------

// Calls the backend. Returns the JSON data, or throws an Error with a readable message.
async function api(method, url, body) {
    const options = { method: method, headers: {} };
    if (body instanceof FormData) {
        options.body = body;               // file upload: the browser sets the content type
    } else if (body !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch(url, options);
    } catch (e) {
        throw new Error("Cannot reach the server. Is the Spring Boot app running?");
    }

    if (response.status === 204) {
        return null;                       // "No Content" (used by DELETE)
    }

    if (response.status === 401) {         // not logged in (or session ended)
        window.location.href = "login.html";
        throw new Error("Please log in first");
    }

    let data = null;
    try {
        data = await response.json();
    } catch (e) {
        data = null;
    }

    if (!response.ok) {
        let message = "Request failed (status " + response.status + ")";
        if (data && data.validationErrors) {
            message = Object.values(data.validationErrors).join(". ");
        } else if (data && data.message) {
            message = data.message;
        }
        throw new Error(message);
    }
    return data;
}

// Escapes text so names typed by users cannot break the page
function esc(text) {
    const div = document.createElement("div");
    div.textContent = text === null || text === undefined ? "" : String(text);
    return div.innerHTML;
}

function money(value) {
    return RUPEE + Number(value).toFixed(2);
}

let toastTimer = null;
function showToast(message, isError) {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.className = "toast" + (isError ? " error" : "");
    toast.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toast.hidden = true; }, 4500);
}

function formatDate(isoText) {
    // "2026-10-30T14:35:20.123456" -> "2026-10-30 14:35"
    return String(isoText).replace("T", " ").substring(0, 16);
}

// ---------------------------------------------------------------------
//  Page navigation (Menu / Customers / Orders)
// ---------------------------------------------------------------------
document.querySelectorAll(".nav-btn").forEach(function (button) {
    button.addEventListener("click", function () {
        showPage(button.dataset.page);
    });
});

function showPage(name) {
    document.querySelectorAll(".page").forEach(function (page) {
        page.hidden = page.id !== "page-" + name;
    });
    document.querySelectorAll(".nav-btn").forEach(function (button) {
        button.classList.toggle("active", button.dataset.page === name);
    });

    if (name === "dashboard") { loadDashboard(false); }
    if (name === "sms") { loadSms(false); }
    if (name === "messages") { loadMessages(false); }
    if (name === "foods") { loadFoods(); }
    if (name === "customers") { loadCustomers(); }
    if (name === "orders") { loadOrderPage(); }
}

// ---------------------------------------------------------------------
//  FOODS
// ---------------------------------------------------------------------
async function loadFoods() {
    try {
        allFoods = await api("GET", "/foods");
        renderFoods();
    } catch (e) {
        showToast(e.message, true);
    }
}

function renderFoods() {
    const onlyAvailable = document.getElementById("only-available").checked;
    const grid = document.getElementById("foods-grid");

    let foods = allFoods;
    if (onlyAvailable) {
        foods = allFoods.filter(function (food) { return food.available; });
    }

    if (foods.length === 0) {
        grid.innerHTML = '<p class="empty">No food items yet.' + (isAdmin() ? " Add one using the form above." : "") + "</p>";
        return;
    }

    const stamp = Date.now();     // makes the browser load fresh photos after an upload
    let html = "";
    foods.forEach(function (food) {
        html += '<article class="food-card' + (food.available ? "" : " unavailable") + '">' +
            '<img class="food-img" src="/foods/' + food.id + "/image?t=" + stamp + '" alt="' + esc(food.name) + '" loading="lazy">' +
            '<div class="food-body">' +
            '<div class="food-name">' + esc(food.name) + "</div>" +
            '<div class="food-desc">' + esc(food.description) + "</div>" +
            '<div class="food-meta"><span class="food-price">' + money(food.price) + "</span>" +
            (food.available
                ? '<span class="badge yes">Available</span>'
                : '<span class="badge no">Not available</span>') + "</div>" +
            (isAdmin()
                ? '<div class="food-actions">' +
                  '<button class="btn ghost small" data-action="edit" data-id="' + food.id + '">Edit</button>' +
                  '<button class="btn danger small" data-action="delete" data-id="' + food.id + '">Delete</button>' +
                  "</div>"
                : "") +
            "</div></article>";
    });
    grid.innerHTML = html;
}

document.getElementById("only-available").addEventListener("change", renderFoods);

// Edit / Delete buttons inside the food cards
document.getElementById("foods-grid").addEventListener("click", async function (event) {
    const button = event.target.closest("button");
    if (!button) { return; }
    const id = Number(button.dataset.id);

    if (button.dataset.action === "edit") {
        const food = allFoods.find(function (f) { return f.id === id; });
        document.getElementById("food-id").value = food.id;
        document.getElementById("food-name").value = food.name;
        document.getElementById("food-price").value = food.price;
        document.getElementById("food-description").value = food.description || "";
        document.getElementById("food-available").checked = food.available;
        document.getElementById("food-form-title").textContent = "Edit food item #" + food.id;
        document.getElementById("food-save-btn").textContent = "Save changes";
        document.getElementById("food-cancel-btn").hidden = false;
        document.getElementById("food-image").value = "";
        showImagePreview("/foods/" + food.id + "/image?t=" + Date.now());
        document.getElementById("food-remove-image-btn").hidden = !food.hasImage;
        window.scrollTo({ top: 0, behavior: "smooth" });
    }

    if (button.dataset.action === "delete") {
        if (!confirm("Delete this food item?")) { return; }
        try {
            await api("DELETE", "/foods/" + id);
            showToast("Food item deleted");
            loadFoods();
        } catch (e) {
            showToast(e.message, true);
        }
    }
});

function resetFoodForm() {
    document.getElementById("food-form").reset();
    document.getElementById("food-id").value = "";
    document.getElementById("food-available").checked = true;
    document.getElementById("food-form-title").textContent = "Add a food item";
    document.getElementById("food-save-btn").textContent = "Add food";
    document.getElementById("food-cancel-btn").hidden = true;
    document.getElementById("food-image").value = "";
    document.getElementById("food-image-preview").hidden = true;
    document.getElementById("food-remove-image-btn").hidden = true;
}

// ----- food photo helpers -----
function showImagePreview(url) {
    const preview = document.getElementById("food-image-preview");
    preview.src = url;
    preview.hidden = false;
}

// Shrinks a big photo (max 700 px, JPEG) so that it is always smaller than the 1 MB upload limit
function shrinkImage(file) {
    return new Promise(function (resolve) {
        const url = URL.createObjectURL(file);
        const image = new Image();
        image.onload = function () {
            const scale = Math.min(1, 700 / Math.max(image.width, image.height));
            const canvas = document.createElement("canvas");
            canvas.width = Math.round(image.width * scale);
            canvas.height = Math.round(image.height * scale);
            const context = canvas.getContext("2d");
            context.fillStyle = "#ffffff";                       // transparent PNG parts become white
            context.fillRect(0, 0, canvas.width, canvas.height);
            context.drawImage(image, 0, 0, canvas.width, canvas.height);
            URL.revokeObjectURL(url);
            canvas.toBlob(function (blob) { resolve(blob || file); }, "image/jpeg", 0.85);
        };
        image.onerror = function () { URL.revokeObjectURL(url); resolve(file); };
        image.src = url;
    });
}

async function uploadFoodImage(foodId, file) {
    const smallImage = await shrinkImage(file);
    const form = new FormData();
    form.append("file", smallImage, "food.jpg");
    await api("POST", "/foods/" + foodId + "/image", form);
}

document.getElementById("food-image").addEventListener("change", function () {
    const file = this.files[0];
    if (file) {
        showImagePreview(URL.createObjectURL(file));
    }
});

document.getElementById("food-remove-image-btn").addEventListener("click", async function () {
    const id = document.getElementById("food-id").value;
    if (!id) { return; }
    try {
        await api("DELETE", "/foods/" + id + "/image");
        showToast("Photo removed. The default picture will be shown.");
        document.getElementById("food-remove-image-btn").hidden = true;
        showImagePreview("/foods/" + id + "/image?t=" + Date.now());
        loadFoods();
    } catch (e) {
        showToast(e.message, true);
    }
});

document.getElementById("food-cancel-btn").addEventListener("click", resetFoodForm);

document.getElementById("food-form").addEventListener("submit", async function (event) {
    event.preventDefault();

    const id = document.getElementById("food-id").value;
    const priceText = document.getElementById("food-price").value;

    const food = {
        name: document.getElementById("food-name").value,
        description: document.getElementById("food-description").value,
        price: priceText === "" ? null : Number(priceText),
        available: document.getElementById("food-available").checked
    };

    const imageFile = document.getElementById("food-image").files[0];

    try {
        let savedFood;
        if (id) {
            savedFood = await api("PUT", "/foods/" + id, food);
        } else {
            savedFood = await api("POST", "/foods", food);
        }
        if (imageFile) {
            await uploadFoodImage(savedFood.id, imageFile);
        }
        showToast(id ? "Food item updated" : "Food item added");
        resetFoodForm();
        loadFoods();
    } catch (e) {
        showToast(e.message, true);
    }
});

// ---------------------------------------------------------------------
//  CUSTOMERS
// ---------------------------------------------------------------------
async function loadCustomers() {
    try {
        const customers = await api("GET", "/customers");
        const body = document.getElementById("customers-body");

        if (customers.length === 0) {
            body.innerHTML = '<tr><td colspan="4" class="empty">No customers yet. Register one using the form above.</td></tr>';
            return;
        }

        let html = "";
        customers.forEach(function (customer) {
            html += "<tr><td>" + customer.id + "</td><td>" + esc(customer.name) + "</td><td>" +
                esc(customer.email) + "</td><td>" + esc(customer.phone) + "</td></tr>";
        });
        body.innerHTML = html;
    } catch (e) {
        showToast(e.message, true);
    }
}

document.getElementById("customer-form").addEventListener("submit", async function (event) {
    event.preventDefault();

    const customer = {
        name: document.getElementById("customer-name").value,
        email: document.getElementById("customer-email").value,
        phone: document.getElementById("customer-phone").value
    };

    try {
        await api("POST", "/customers", customer);
        showToast("Customer registered");
        document.getElementById("customer-form").reset();
        loadCustomers();
    } catch (e) {
        showToast(e.message, true);
    }
});

// ---------------------------------------------------------------------
//  ORDERS
// ---------------------------------------------------------------------
async function loadOrderPage() {
    try {
        // Only customers place orders, so only they need the food list
        if (!isAdmin()) {
            availableFoods = await api("GET", "/foods/available");
            resetOrderItems();
        }
        loadOrders();
    } catch (e) {
        showToast(e.message, true);
    }
}

function foodOptionsHtml() {
    let html = "";
    availableFoods.forEach(function (food) {
        html += '<option value="' + food.id + '" data-price="' + food.price + '">' +
            esc(food.name) + " - " + money(food.price) + "</option>";
    });
    return html;
}

function addItemRow() {
    if (availableFoods.length === 0) {
        showToast("No food is available. Add or enable food items in the Menu page.", true);
        return;
    }
    const row = document.createElement("div");
    row.className = "item-row";
    row.innerHTML =
        '<img class="item-thumb" src="/foods/' + availableFoods[0].id + '/image" alt="">' +
        '<select class="item-food" aria-label="Food item">' + foodOptionsHtml() + "</select>" +
        '<input type="number" class="item-qty" min="1" value="1" aria-label="Quantity">' +
        '<button type="button" class="btn danger small remove-item">Remove</button>';
    document.getElementById("order-items").appendChild(row);
    updateTotal();
}

function resetOrderItems() {
    document.getElementById("order-items").innerHTML = "";
    if (availableFoods.length > 0) {
        addItemRow();
    }
    updateTotal();
}

// Total shown here is only a preview. The server calculates the real total.
function updateTotal() {
    let total = 0;
    document.querySelectorAll("#order-items .item-row").forEach(function (row) {
        const select = row.querySelector(".item-food");
        const quantity = Number(row.querySelector(".item-qty").value) || 0;
        const option = select.options[select.selectedIndex];
        if (option) {
            total += Number(option.dataset.price) * quantity;
        }
    });
    document.getElementById("order-total").textContent = money(total);
}

document.getElementById("add-item-btn").addEventListener("click", addItemRow);

document.getElementById("order-items").addEventListener("input", updateTotal);
document.getElementById("order-items").addEventListener("change", function (event) {
    if (event.target.classList.contains("item-food")) {
        // show the photo of the chosen food
        event.target.closest(".item-row").querySelector(".item-thumb").src = "/foods/" + event.target.value + "/image";
    }
    updateTotal();
});
document.getElementById("order-items").addEventListener("click", function (event) {
    if (event.target.classList.contains("remove-item")) {
        event.target.closest(".item-row").remove();
        updateTotal();
    }
});

document.getElementById("place-order-btn").addEventListener("click", async function () {
    const items = [];
    document.querySelectorAll("#order-items .item-row").forEach(function (row) {
        items.push({
            foodId: Number(row.querySelector(".item-food").value),
            quantity: Number(row.querySelector(".item-qty").value)
        });
    });
    if (items.length === 0) {
        showToast("Add at least one food item to the order.", true);
        return;
    }

    try {
        const order = await api("POST", "/orders", { items: items });
        showToast("Order #" + order.id + " placed. Total " + money(order.totalAmount));
        resetOrderItems();
        loadOrders();
        openPayDialog(order.id, order.totalAmount);
    } catch (e) {
        showToast(e.message, true);
    }
});

async function loadOrders(silent) {
    try {
        const orders = await api("GET", "/orders");
        const list = document.getElementById("orders-list");

        if (orders.length === 0) {
            list.innerHTML = '<p class="empty">' + (isAdmin() ? "No orders received yet." : "You have not placed any orders yet.") + "</p>";
            return;
        }

        // newest order first
        orders.sort(function (a, b) { return b.id - a.id; });

        const statuses = ["PENDING", "PREPARING", "COMPLETED", "CANCELLED"];
        let html = "";

        orders.forEach(function (order) {
            let itemsHtml = "";
            order.items.forEach(function (item) {
                itemsHtml += '<li><img class="thumb" src="/foods/' + item.foodId + '/image" alt="">' +
                    item.quantity + " x " + esc(item.foodName) +
                    " at " + money(item.unitPrice) + " = " + money(item.subtotal) + "</li>";
            });

            let optionsHtml = "";
            statuses.forEach(function (status) {
                optionsHtml += '<option value="' + status + '"' +
                    (status === order.status ? " selected" : "") + ">" + status + "</option>";
            });

            html += '<article class="order-card st-' + order.status + '">' +
                '<div class="order-top">' +
                '<div><div class="order-title">Order #' + order.id + " for " + esc(order.customerName) + "</div>" +
                '<div class="order-meta">' + formatDate(order.orderDateTime) + "</div></div>" +
                (isAdmin()
                    ? '<select class="status-select" data-id="' + order.id + '" aria-label="Order status">' +
                      optionsHtml + "</select>"
                    : '<span class="badge status-' + order.status + '">' + order.status + "</span>") +
                "</div>" +
                (order.status === "COMPLETED"
                    ? '<p class="ready-note">Ready for pickup' + (isAdmin() ? " (SMS sent to the customer)" : " - an SMS was sent to your phone") + "</p>"
                    : "") +
                "<ul>" + itemsHtml + "</ul>" +
                paymentLineHtml(order) +
                '<div class="order-bottom"><strong>Total ' + money(order.totalAmount) + "</strong>" +
                '<div class="order-buttons">' + orderButtonsHtml(order) + "</div>" +
                "</div>" +
                "</article>";
        });
        list.innerHTML = html;
    } catch (e) {
        if (!silent) { showToast(e.message, true); }
    }
}

// Payment line shown inside every order card
function paymentLineHtml(order) {
    if (!order.paymentStatus) {
        return '<div class="order-pay">No payment record (old order)</div>';
    }
    let text = '<span class="badge pay-' + order.paymentStatus + '">' + order.paymentStatus + "</span>";
    if (order.paymentMethod) { text += "via " + order.paymentMethod; }
    if (order.transactionId) { text += " (" + esc(order.transactionId) + ")"; }
    return '<div class="order-pay">Payment: ' + text + "</div>";
}

// Buttons shown at the bottom of an order card
function orderButtonsHtml(order) {
    const notFinished = order.status !== "CANCELLED" && order.status !== "COMPLETED";
    const notPaid = order.paymentStatus === "PENDING" || order.paymentStatus === "FAILED";
    let html = "";

    if (isAdmin()) {
        if (notFinished && notPaid) {
            html += '<button class="btn ghost small mark-paid" data-id="' + order.id + '">Mark payment received</button>';
        }
    } else {
        if (order.status !== "CANCELLED" && notPaid) {
            html += '<button class="btn primary small pay-order" data-id="' + order.id +
                '" data-amount="' + order.totalAmount + '">Pay now</button>';
        }
        if (order.status === "PENDING") {
            html += '<button class="btn danger small cancel-order" data-id="' + order.id + '">Cancel order</button>';
        }
    }
    return html;
}

// Changing the status drop-down calls PATCH /orders/{id}/status
document.getElementById("orders-list").addEventListener("change", async function (event) {
    if (!event.target.classList.contains("status-select")) { return; }

    const id = event.target.dataset.id;
    try {
        await api("PATCH", "/orders/" + id + "/status", { status: event.target.value });
        showToast("Order #" + id + " is now " + event.target.value);
    } catch (e) {
        showToast(e.message, true);
    }
    loadOrders();   // reload so the screen always matches the database
});

// ---------------------------------------------------------------------
//  Start: show the Menu page
// ---------------------------------------------------------------------
document.getElementById("logout-btn").addEventListener("click", async function () {
    try {
        await fetch("/logout", { method: "POST" });
    } catch (e) {
        // ignore - we go to the login page anyway
    }
    window.location.href = "login.html";
});

async function init() {
    try {
        currentUser = await api("GET", "/auth/me");
    } catch (e) {
        return;     // api() already sent the browser to the login page
    }

    document.getElementById("user-name").textContent = currentUser.name;
    document.getElementById("user-role").textContent = isAdmin() ? "Admin" : "Customer";

    // Show or hide parts of the page depending on the role
    document.querySelectorAll(".admin-only").forEach(function (element) {
        element.hidden = !isAdmin();
    });
    document.querySelectorAll(".user-only").forEach(function (element) {
        element.hidden = isAdmin();
    });

    document.getElementById("orders-nav").textContent = isAdmin() ? "Orders" : "My orders";
    document.getElementById("orders-title").textContent = isAdmin() ? "Orders received" : "My orders";
    document.getElementById("orders-heading").textContent = isAdmin() ? "All orders" : "Your orders";

    showPage(isAdmin() ? "dashboard" : "foods");
}

// ---------------------------------------------------------------------
//  DASHBOARD (admin)
// ---------------------------------------------------------------------
async function loadDashboard(silent) {
    try {
        const data = await api("GET", "/admin/dashboard");
        document.getElementById("stat-today-orders").textContent = data.todayOrders;
        document.getElementById("stat-today-sales").textContent = money(data.todaySales);
        document.getElementById("stat-pending").textContent = data.pendingOrders;
        document.getElementById("stat-total-orders").textContent = data.totalOrders;
        document.getElementById("stat-total-sales").textContent = money(data.totalSales);

        const body = document.getElementById("top-foods-body");
        if (data.topFoods.length === 0) {
            body.innerHTML = '<tr><td colspan="3" class="empty">No orders yet.</td></tr>';
            return;
        }
        let html = "";
        data.topFoods.forEach(function (food, index) {
            html += "<tr><td>" + (index + 1) + "</td><td>" + esc(food.name) + "</td><td>" +
                food.quantitySold + "</td></tr>";
        });
        body.innerHTML = html;
    } catch (e) {
        if (!silent) { showToast(e.message, true); }
    }
}

// ---------------------------------------------------------------------
//  Customer cancels own PENDING order
// ---------------------------------------------------------------------
document.getElementById("orders-list").addEventListener("click", async function (event) {
    const button = event.target.closest(".cancel-order");
    if (!button) { return; }
    if (!confirm("Cancel this order?")) { return; }

    try {
        await api("PATCH", "/orders/" + button.dataset.id + "/cancel");
        showToast("Order cancelled");
    } catch (e) {
        showToast(e.message, true);
    }
    loadOrders();
});

// ---------------------------------------------------------------------
//  DUMMY PAYMENT (customer)
// ---------------------------------------------------------------------
let payOrderId = null;

function openPayDialog(orderId, amount) {
    payOrderId = orderId;
    document.getElementById("pay-order-id").textContent = orderId;
    document.getElementById("pay-amount").textContent = money(amount);
    document.getElementById("pay-upi-id").value = "";
    document.getElementById("pay-card-number").value = "";
    document.querySelector('input[name="pay-method"][value="UPI"]').checked = true;
    showPayFields();
    document.getElementById("pay-dialog").showModal();
}

function selectedPayMethod() {
    return document.querySelector('input[name="pay-method"]:checked').value;
}

function showPayFields() {
    const method = selectedPayMethod();
    document.getElementById("pay-upi-box").hidden = method !== "UPI";
    document.getElementById("pay-card-box").hidden = method !== "CARD";
    document.getElementById("pay-cash-box").hidden = method !== "CASH";
    document.getElementById("pay-confirm-btn").textContent = method === "CASH" ? "Confirm" : "Pay now";
}

document.querySelectorAll('input[name="pay-method"]').forEach(function (radio) {
    radio.addEventListener("change", showPayFields);
});

document.getElementById("pay-later-btn").addEventListener("click", function () {
    document.getElementById("pay-dialog").close();
});

document.getElementById("pay-confirm-btn").addEventListener("click", async function () {
    const method = selectedPayMethod();
    const body = { method: method };
    if (method === "UPI") { body.upiId = document.getElementById("pay-upi-id").value; }
    if (method === "CARD") { body.cardNumber = document.getElementById("pay-card-number").value; }

    try {
        const order = await api("POST", "/orders/" + payOrderId + "/pay", body);
        document.getElementById("pay-dialog").close();

        if (order.paymentStatus === "PAID") {
            showToast("Payment successful. Transaction " + order.transactionId);
        } else if (order.paymentStatus === "FAILED") {
            showToast("Payment declined (test rule). Press Pay now to try again.", true);
        } else {
            showToast("Pay the cash at the counter. The staff will confirm it.");
        }
        loadOrders();
    } catch (e) {
        showToast(e.message, true);     // for example: invalid UPI id (the window stays open)
    }
});

// "Pay now" (customer) and "Mark payment received" (admin) buttons inside the order cards
document.getElementById("orders-list").addEventListener("click", async function (event) {
    const payButton = event.target.closest(".pay-order");
    if (payButton) {
        openPayDialog(payButton.dataset.id, payButton.dataset.amount);
        return;
    }

    const paidButton = event.target.closest(".mark-paid");
    if (paidButton) {
        try {
            await api("PATCH", "/orders/" + paidButton.dataset.id + "/payment-received");
            showToast("Payment marked as received");
        } catch (e) {
            showToast(e.message, true);
        }
        loadOrders();
    }
});

// ---------------------------------------------------------------------
//  MY MESSAGES (customer) - the dummy SMS alerts sent to the customer
// ---------------------------------------------------------------------
async function loadMessages(silent) {
    try {
        const messages = await api("GET", "/messages/my");
        const body = document.getElementById("messages-body");

        if (messages.length === 0) {
            body.innerHTML = '<tr><td colspan="3" class="empty">No messages yet. You get an SMS when you place an order, pay, and when it is ready.</td></tr>';
            return;
        }
        let html = "";
        messages.forEach(function (message) {
            html += "<tr><td>" + formatDate(message.sentAt) + "</td><td>#" + message.orderId +
                '</td><td class="sms-message">' + esc(message.message) + "</td></tr>";
        });
        body.innerHTML = html;
    } catch (e) {
        if (!silent) { showToast(e.message, true); }
    }
}

// ---------------------------------------------------------------------
//  DUMMY SMS LOG (admin)
// ---------------------------------------------------------------------
async function loadSms(silent) {
    try {
        const logs = await api("GET", "/admin/sms");
        const body = document.getElementById("sms-body");

        if (logs.length === 0) {
            body.innerHTML = '<tr><td colspan="4" class="empty">No SMS sent yet. An SMS is sent when you mark a paid order as COMPLETED.</td></tr>';
            return;
        }
        let html = "";
        logs.forEach(function (log) {
            html += "<tr><td>" + formatDate(log.sentAt) + "</td><td>" + esc(log.phoneNumber) + "</td><td>#" +
                log.orderId + '</td><td class="sms-message">' + esc(log.message) + "</td></tr>";
        });
        body.innerHTML = html;
    } catch (e) {
        if (!silent) { showToast(e.message, true); }
    }
}

// ---------------------------------------------------------------------
//  Auto-refresh every 10 seconds (new orders and status changes appear by themselves)
// ---------------------------------------------------------------------
setInterval(function () {
    if (currentUser === null || document.hidden) { return; }

    // do not refresh while the admin is choosing a status
    const active = document.activeElement;
    if (active && active.classList && active.classList.contains("status-select")) { return; }

    if (!document.getElementById("page-orders").hidden) { loadOrders(true); }
    if (!document.getElementById("page-dashboard").hidden) { loadDashboard(true); }
    if (!document.getElementById("page-sms").hidden) { loadSms(true); }
    if (!document.getElementById("page-messages").hidden) { loadMessages(true); }
}, 10000);

init();
