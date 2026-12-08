(function () {
    'use strict';

    function getCsrfHeaders() {
        var tokenMeta = document.querySelector('meta[name="_csrf"]');
        var headerMeta = document.querySelector('meta[name="_csrf_header"]');
        var headers = { 'X-Requested-With': 'XMLHttpRequest' };
        if (tokenMeta && headerMeta && tokenMeta.content) {
            headers[headerMeta.content] = tokenMeta.content;
        }
        return headers;
    }

    function formatVnd(amount) {
        return Number(amount || 0).toLocaleString('de-DE') + 'đ';
    }

    function resolveImageSrc(raw) {
        var src = raw ? String(raw).trim() : '';
        if (!src) return '/images_simmen/default.jpg';
        if (/^https?:\/\//i.test(src)) return src;
        return src.charAt(0) === '/' ? src : '/' + src;
    }

    function toast(message, type) {
        var container = document.getElementById('smToastContainer');
        if (!container || !message) return;

        var box = document.createElement('div');
        box.className = 'sm-toast';
        box.setAttribute('role', 'status');

        var iconPaths = type === 'warn'
            ? 'M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z|M12 9v4|M12 17h.01'
            : 'M22 11.08V12a10 10 0 1 1-5.93-9.14|M9 11l3 3L22 4';
        var icon = createLucideSvg(iconPaths, 16);
        icon.setAttribute('class', 'sm-gold-text flex-shrink-0');

        var text = document.createElement('span');
        text.textContent = message;

        box.appendChild(icon);
        box.appendChild(text);
        container.appendChild(box);

        setTimeout(function () {
            box.style.opacity = '0';
            box.style.transform = 'translateY(8px)';
            box.style.transition = 'opacity 0.25s ease, transform 0.25s ease';
            setTimeout(function () {
                if (box.parentNode) box.parentNode.removeChild(box);
            }, 260);
        }, 3200);
    }

    function updateCartBadges(count) {
        document.querySelectorAll('[data-cart-badge]').forEach(function (el) {
            el.textContent = String(count || 0);
        });
    }

    function createLucideSvg(pathSpecs, size) {
        var ns = 'http://www.w3.org/2000/svg';
        var svg = document.createElementNS(ns, 'svg');
        svg.setAttribute('viewBox', '0 0 24 24');
        svg.setAttribute('width', String(size || 16));
        svg.setAttribute('height', String(size || 16));
        svg.setAttribute('fill', 'none');
        svg.setAttribute('stroke', 'currentColor');
        svg.setAttribute('stroke-width', '1.75');
        svg.setAttribute('stroke-linecap', 'round');
        svg.setAttribute('stroke-linejoin', 'round');
        svg.setAttribute('aria-hidden', 'true');
        pathSpecs.split('|').forEach(function (d) {
            var p = document.createElementNS(ns, 'path');
            p.setAttribute('d', d.trim());
            svg.appendChild(p);
        });
        return svg;
    }

    function renderCartDrawer(payload) {
        if (!payload) return;
        updateCartBadges(payload.totalItems);

        var itemsWrap = document.getElementById('smCartDrawerItems');
        var emptyBox = document.getElementById('smCartDrawerEmpty');
        var footerBox = document.getElementById('smCartDrawerFooter');
        var totalEl = document.getElementById('smCartDrawerTotal');
        var freeshipText = document.getElementById('smCartFreeshipText');
        var freeshipBar = document.getElementById('smCartFreeshipBar');

        if (Array.isArray(payload.syncNotices) && payload.syncNotices.length > 0) {
            payload.syncNotices.forEach(function (notice) {
                if (notice) toast(notice, 'warn');
            });
        }

        if (freeshipText && freeshipBar) {
            var pct = Math.max(0, Math.min(1, Number(payload.freeshipPercent || 0) / 100));
            freeshipBar.style.transform = 'scaleX(' + pct + ')';
            if ((payload.remainingForFreeship || 0) <= 0 && payload.totalItems > 0) {
                freeshipText.textContent = 'Bạn đã đạt điều kiện Miễn phí giao hàng!';
            } else {
                freeshipText.textContent = 'Mua thêm ' + formatVnd(payload.remainingForFreeship) + ' để được Miễn phí giao hàng';
            }
        }

        if (!itemsWrap || !emptyBox || !footerBox) return;

        while (itemsWrap.firstChild) {
            itemsWrap.removeChild(itemsWrap.firstChild);
        }

        if (!payload.items || payload.items.length === 0) {
            emptyBox.classList.remove('d-none');
            footerBox.classList.add('d-none');
            return;
        }

        emptyBox.classList.add('d-none');
        footerBox.classList.remove('d-none');
        if (totalEl) totalEl.textContent = formatVnd(payload.totalAmount);

        payload.items.forEach(function (item) {
            var row = document.createElement('div');
            row.className = 'd-flex gap-3 py-3 border-bottom align-items-start';

            var img = document.createElement('img');
            img.src = resolveImageSrc(item.image);
            img.alt = item.productName;
            img.width = 64;
            img.height = 80;
            img.className = 'rounded border flex-shrink-0';
            img.style.width = '64px';
            img.style.height = '80px';
            img.style.objectFit = 'cover';

            var info = document.createElement('div');
            info.className = 'flex-grow-1 min-w-0';

            var titleLink = document.createElement('a');
            titleLink.href = '/product-detail/' + item.productId;
            titleLink.className = 'fw-semibold small text-dark text-decoration-none d-block text-truncate';
            titleLink.textContent = item.productName;

            var meta = document.createElement('div');
            meta.className = 'small text-muted mt-1';
            var colorLabel = item.colorName && item.colorName !== 'Mặc định' ? ' · ' + item.colorName : '';
            meta.textContent = 'Size ' + item.size + colorLabel + ' · ' + formatVnd(item.price);

            var controls = document.createElement('div');
            controls.className = 'd-flex align-items-center justify-content-between mt-2';

            var qtyGroup = document.createElement('div');
            qtyGroup.className = 'btn-group btn-group-sm';

            var decBtn = document.createElement('button');
            decBtn.type = 'button';
            decBtn.className = 'btn btn-secondary btn-icon btn-sm';
            decBtn.setAttribute('aria-label', 'Giảm số lượng');
            decBtn.appendChild(createLucideSvg('M5 12h14', 14));
            decBtn.addEventListener('click', function () {
                updateDrawerItem(item.key, item.quantity - 1);
            });

            var qtySpan = document.createElement('span');
            qtySpan.className = 'btn btn-secondary btn-sm disabled fw-semibold sm-tabular';
            qtySpan.textContent = String(item.quantity);

            var incBtn = document.createElement('button');
            incBtn.type = 'button';
            incBtn.className = 'btn btn-secondary btn-icon btn-sm';
            incBtn.setAttribute('aria-label', 'Tăng số lượng');
            incBtn.appendChild(createLucideSvg('M5 12h14|M12 5v14', 14));
            incBtn.addEventListener('click', function () {
                updateDrawerItem(item.key, item.quantity + 1);
            });

            qtyGroup.appendChild(decBtn);
            qtyGroup.appendChild(qtySpan);
            qtyGroup.appendChild(incBtn);

            var removeBtn = document.createElement('button');
            removeBtn.type = 'button';
            removeBtn.className = 'btn btn-danger btn-icon btn-sm';
            removeBtn.setAttribute('aria-label', 'Xóa ' + (item.productName || 'sản phẩm'));
            removeBtn.title = 'Xóa';
            removeBtn.appendChild(createLucideSvg('M3 6h18|M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6|M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2', 14));
            removeBtn.addEventListener('click', function () {
                removeDrawerItem(item.key);
            });

            controls.appendChild(qtyGroup);
            controls.appendChild(removeBtn);
            info.appendChild(titleLink);
            info.appendChild(meta);
            info.appendChild(controls);

            row.appendChild(img);
            row.appendChild(info);
            itemsWrap.appendChild(row);
        });
    }

    function parseApiJsonResponse(r, unauthMessage) {
        if (!r) return Promise.resolve(null);
        if (r.status === 401 || (r.redirected && r.url && r.url.indexOf('/login') !== -1)) {
            toast(unauthMessage || 'Vui lòng đăng nhập để tiếp tục.', 'warn');
            return Promise.resolve(null);
        }
        if (!r.ok) {
            return r.json().catch(function () { return null; }).then(function (errData) {
                var fallbackMsg = r.status === 403
                    ? 'Phiên làm việc đã hết hạn. Vui lòng tải lại trang.'
                    : (r.status === 429
                        ? 'Bạn thao tác quá nhanh, vui lòng thử lại sau giây lát.'
                        : 'Không thể xử lý yêu cầu lúc này.');
                toast((errData && errData.message) ? errData.message : fallbackMsg, 'warn');
                return null;
            });
        }
        return r.json();
    }

    function syncCartPageFromPayload(payload) {
        if (!payload) return;
        var table = document.querySelector('.sm-cart-stacked');
        if (!table) return;

        var items = Array.isArray(payload.items) ? payload.items : [];
        if (items.length === 0) {
            window.location.reload();
            return;
        }

        var itemsByKey = {};
        items.forEach(function (it) {
            if (it && it.key) itemsByKey[it.key] = it;
        });

        var rowForms = table.querySelectorAll('form[data-cart-row-form]');
        var renderedKeys = {};
        rowForms.forEach(function (form) {
            var keyInput = form.querySelector('input[name="key"]');
            var qtyInput = form.querySelector('input[name="quantity"]');
            var row = form.closest('tr');
            var key = keyInput ? keyInput.value : '';
            var matched = key ? itemsByKey[key] : null;
            if (!matched) {
                if (row) row.remove();
                return;
            }
            renderedKeys[key] = true;
            if (qtyInput) {
                qtyInput.value = String(matched.quantity);
                if (matched.stock > 0) qtyInput.max = String(matched.stock);
            }
            if (row) {
                var lineTotalEl = row.querySelector('[data-cart-line-total]');
                if (lineTotalEl) lineTotalEl.textContent = formatVnd(matched.subTotal);
            }
        });

        var needsReload = items.some(function (it) { return it && it.key && !renderedKeys[it.key]; });
        if (needsReload) {
            window.location.reload();
            return;
        }

        var countText = document.getElementById('smCartCountText');
        var summaryQty = document.getElementById('smCartSummaryQty');
        var subtotalEl = document.getElementById('smCartSubtotal');
        var shippingEl = document.getElementById('smCartShipping');
        var estTotalEl = document.getElementById('smCartEstimatedTotal');
        var freeshipMsg = document.getElementById('smCartFreeshipMsg');
        var freeshipFill = document.getElementById('smCartFreeshipFill');

        var shipping = typeof payload.shippingFee === 'number'
            ? payload.shippingFee
            : ((payload.totalAmount > 0 && (payload.remainingForFreeship || 0) === 0) ? 0 : (payload.totalAmount > 0 ? 30000 : 0));
        if (countText) countText.textContent = String(payload.totalItems || 0);
        if (summaryQty) summaryQty.textContent = String(payload.totalItems || 0) + ' sản phẩm';
        if (subtotalEl) subtotalEl.textContent = formatVnd(payload.totalAmount);
        if (shippingEl) {
            shippingEl.textContent = shipping === 0 ? 'Miễn phí' : formatVnd(shipping);
            shippingEl.classList.toggle('text-success', shipping === 0);
        }
        if (estTotalEl) estTotalEl.textContent = formatVnd((payload.totalAmount || 0) + shipping);
        if (freeshipFill) {
            var pct = Math.max(0, Math.min(1, Number(payload.freeshipPercent || 0) / 100));
            freeshipFill.style.transform = 'scaleX(' + pct + ')';
        }
        if (freeshipMsg) {
            freeshipMsg.textContent = (payload.remainingForFreeship || 0) <= 0 && payload.totalAmount > 0
                ? 'Đã đủ điều kiện Miễn phí giao hàng!'
                : 'Mua thêm ' + formatVnd(payload.remainingForFreeship) + ' để được Freeship';
        }
    }

    function openCartDrawer() {
        var drawerEl = document.getElementById('smCartDrawer');
        if (!drawerEl || typeof bootstrap === 'undefined') return;
        fetch('/api/cart')
            .then(function (r) { return parseApiJsonResponse(r); })
            .then(function (payload) {
                if (!payload) return;
                renderCartDrawer(payload);
                syncCartPageFromPayload(payload);
                bootstrap.Offcanvas.getOrCreateInstance(drawerEl).show();
            })
            .catch(function () {});
    }

    function updateDrawerItem(key, qty) {
        var body = new URLSearchParams();
        body.set('key', key);
        body.set('quantity', String(qty));
        fetch('/api/cart/update', {
            method: 'POST',
            headers: Object.assign({ 'Content-Type': 'application/x-www-form-urlencoded' }, getCsrfHeaders()),
            body: body.toString()
        })
            .then(function (r) { return parseApiJsonResponse(r); })
            .then(function (payload) {
                if (!payload) return;
                renderCartDrawer(payload);
                syncCartPageFromPayload(payload);
                if (payload.status === 'CAPPED_TO_STOCK' || payload.status === 'OUT_OF_STOCK') {
                    toast(payload.message, 'warn');
                }
            })
            .catch(function () {});
    }

    function removeDrawerItem(key) {
        var body = new URLSearchParams();
        body.set('key', key);
        fetch('/api/cart/remove', {
            method: 'POST',
            headers: Object.assign({ 'Content-Type': 'application/x-www-form-urlencoded' }, getCsrfHeaders()),
            body: body.toString()
        })
            .then(function (r) { return parseApiJsonResponse(r); })
            .then(function (payload) {
                if (!payload) return;
                renderCartDrawer(payload);
                syncCartPageFromPayload(payload);
                toast(payload.message);
            })
            .catch(function () {});
    }

    function addToCartAjax(productId, size, quantity, variantId, options) {
        var body = new URLSearchParams();
        body.set('productId', String(productId));
        if (variantId) body.set('variantId', String(variantId));
        if (size) body.set('size', size);
        body.set('quantity', String(quantity || 1));

        return fetch('/api/cart/add', {
            method: 'POST',
            headers: Object.assign({ 'Content-Type': 'application/x-www-form-urlencoded' }, getCsrfHeaders()),
            body: body.toString()
        })
            .then(function (r) { return parseApiJsonResponse(r); })
            .then(function (payload) {
                if (!payload) return null;
                renderCartDrawer(payload);
                syncCartPageFromPayload(payload);
                if (payload.status === 'OUT_OF_STOCK' || payload.status === 'INVALID') {
                    toast(payload.message, 'warn');
                    return payload;
                }
                toast(payload.message, payload.status === 'CAPPED_TO_STOCK' ? 'warn' : 'ok');
                if (!(options && options.skipOpenDrawer)) {
                    var drawerEl = document.getElementById('smCartDrawer');
                    if (drawerEl && typeof bootstrap !== 'undefined') {
                        bootstrap.Offcanvas.getOrCreateInstance(drawerEl).show();
                    }
                }
                return payload;
            });
    }

    function initConfirmModal() {
        var modalEl = document.getElementById('smConfirmModal');
        if (!modalEl) return;
        var msgEl = document.getElementById('smConfirmMessage');
        var okBtn = document.getElementById('smConfirmOkBtn');
        var pendingForm = null;

        document.addEventListener('submit', function (e) {
            var form = e.target;
            if (!(form instanceof HTMLFormElement)) return;
            var msg = form.getAttribute('data-confirm');
            if (!msg || form.dataset.confirmed === 'true') return;

            e.preventDefault();
            pendingForm = form;
            if (msgEl) msgEl.textContent = msg;
            if (typeof bootstrap !== 'undefined') {
                bootstrap.Modal.getOrCreateInstance(modalEl).show();
            }
        });

        if (okBtn) {
            okBtn.addEventListener('click', function () {
                if (pendingForm) {
                    pendingForm.dataset.confirmed = 'true';
                    var targetForm = pendingForm;
                    pendingForm = null;
                    if (typeof bootstrap !== 'undefined') {
                        bootstrap.Modal.getOrCreateInstance(modalEl).hide();
                    }
                    targetForm.submit();
                }
            });
        }
    }

    function initLiveSearch() {
        var input = document.getElementById('smLiveSearchInput');
        var dropdown = document.getElementById('smLiveSearchDropdown');
        if (!input || !dropdown) return;

        var timer = null;
        function hide() {
            dropdown.classList.remove('is-open');
            input.setAttribute('aria-expanded', 'false');
        }

        input.addEventListener('input', function () {
            clearTimeout(timer);
            var q = input.value.trim();
            if (q.length < 1) {
                hide();
                return;
            }
            timer = setTimeout(function () {
                fetch('/api/products/suggest?q=' + encodeURIComponent(q))
                    .then(function (r) { return r.json(); })
                    .then(function (items) {
                        while (dropdown.firstChild) dropdown.removeChild(dropdown.firstChild);
                        if (!items || items.length === 0) {
                            var empty = document.createElement('div');
                            empty.className = 'p-3 small text-muted text-center';
                            empty.textContent = 'Không tìm thấy sản phẩm phù hợp';
                            dropdown.appendChild(empty);
                            dropdown.classList.add('is-open');
                            input.setAttribute('aria-expanded', 'true');
                            return;
                        }
                        items.forEach(function (item) {
                            var a = document.createElement('a');
                            a.href = '/product-detail/' + item.productId;
                            a.className = 'sm-search-item';
                            a.setAttribute('role', 'option');

                            var img = document.createElement('img');
                            img.src = resolveImageSrc(item.image);
                            img.alt = item.productName;
                            img.width = 44;
                            img.height = 54;
                            img.className = 'sm-search-thumb';

                            var meta = document.createElement('div');
                            meta.className = 'flex-grow-1 min-w-0';

                            var title = document.createElement('div');
                            title.className = 'small fw-semibold text-truncate';
                            title.textContent = item.productName;

                            var sub = document.createElement('div');
                            sub.className = 'small sm-gold-text fw-semibold sm-tabular';
                            sub.textContent = formatVnd(item.price);

                            meta.appendChild(title);
                            meta.appendChild(sub);
                            a.appendChild(img);
                            a.appendChild(meta);
                            dropdown.appendChild(a);
                        });
                        dropdown.classList.add('is-open');
                        input.setAttribute('aria-expanded', 'true');
                    })
                    .catch(function () { hide(); });
            }, 220);
        });

        input.addEventListener('keydown', function (e) {
            if (e.key === 'Escape') hide();
        });
        document.addEventListener('click', function (e) {
            if (!input.contains(e.target) && !dropdown.contains(e.target)) {
                hide();
            }
        });
    }

    function initQuickViewModal() {
        var modalEl = document.getElementById('smQuickViewModal');
        if (!modalEl) return;

        var imgEl = document.getElementById('smQvImage');
        var catEl = document.getElementById('smQvCategory');
        var titleEl = document.getElementById('smQvTitle');
        var priceEl = document.getElementById('smQvPrice');
        var descEl = document.getElementById('smQvDesc');
        var sizeWrap = document.getElementById('smQvSizes');
        var qtyInput = document.getElementById('smQvQty');
        var addBtn = document.getElementById('smQvAddBtn');
        var detailLink = document.getElementById('smQvDetailLink');
        var currentProductId = null;
        var currentVariantId = null;
        var currentSize = null;

        function syncQuickViewSelection(radio, basePrice) {
            if (!radio) return;
            currentVariantId = radio.getAttribute('data-variant-id') || null;
            currentSize = radio.value || 'M';
            var stock = Number(radio.getAttribute('data-stock') || 0);
            var price = Number(radio.getAttribute('data-price') || basePrice || 0);
            if (priceEl && price > 0) priceEl.textContent = formatVnd(price);
            if (qtyInput) {
                qtyInput.max = String(Math.max(1, stock));
                if (Number(qtyInput.value || 1) > stock && stock > 0) {
                    qtyInput.value = String(stock);
                }
            }
            if (addBtn) {
                addBtn.disabled = stock <= 0;
                addBtn.textContent = stock <= 0 ? 'Hết hàng' : 'Thêm vào giỏ hàng';
            }
        }

        document.addEventListener('click', function (e) {
            var btn = e.target.closest('[data-quick-view]');
            if (!btn) return;
            e.preventDefault();
            var id = btn.getAttribute('data-quick-view');
            if (!id) return;

            fetch('/api/products/' + encodeURIComponent(id) + '/quick-view')
                .then(function (r) {
                    if (!r.ok) throw new Error('Not found');
                    return r.json();
                })
                .then(function (p) {
                    currentProductId = p.productId;
                    currentVariantId = null;
                    currentSize = null;
                    if (imgEl) { imgEl.src = resolveImageSrc(p.image); imgEl.alt = p.productName; }
                    if (catEl) catEl.textContent = p.categoryName || 'SIMMEN';
                    if (titleEl) titleEl.textContent = p.productName;
                    if (priceEl) priceEl.textContent = formatVnd(p.price);
                    if (descEl) descEl.textContent = p.description || '';
                    if (detailLink) detailLink.href = '/product-detail/' + p.productId;
                    if (qtyInput) {
                        qtyInput.value = '1';
                        qtyInput.max = String(Math.max(1, p.stock || 1));
                    }
                    if (sizeWrap) {
                        while (sizeWrap.firstChild) sizeWrap.removeChild(sizeWrap.firstChild);
                        var variants = Array.isArray(p.variants) ? p.variants : [];
                        if (variants.length > 0) {
                            var colorMap = {};
                            variants.forEach(function (v) {
                                var key = (v.colorName || '').trim().toLowerCase();
                                colorMap[key] = true;
                            });
                            var hasMultipleColors = Object.keys(colorMap).length > 1;
                            var defaultVariant = null;
                            for (var i = 0; i < variants.length; i++) {
                                if ((variants[i].stock || 0) > 0) {
                                    defaultVariant = variants[i];
                                    break;
                                }
                            }
                            if (!defaultVariant) defaultVariant = variants[0];

                            variants.forEach(function (v) {
                                var wrap = document.createElement('div');
                                var radio = document.createElement('input');
                                radio.type = 'radio';
                                radio.name = 'qvSize';
                                radio.id = 'qvVar_' + v.variantId;
                                radio.value = v.size || 'M';
                                radio.setAttribute('data-variant-id', String(v.variantId));
                                radio.setAttribute('data-price', String(v.effectivePrice || p.price));
                                radio.setAttribute('data-stock', String(v.stock || 0));
                                radio.disabled = !v.stock || v.stock <= 0;
                                if (defaultVariant && v.variantId === defaultVariant.variantId) {
                                    radio.checked = true;
                                }
                                radio.addEventListener('change', function () {
                                    if (radio.checked) syncQuickViewSelection(radio, p.price);
                                });

                                var label = document.createElement('label');
                                label.htmlFor = radio.id;
                                label.className = 'gap-1';
                                if (hasMultipleColors) {
                                    var dot = document.createElement('span');
                                    dot.className = 'sm-color-dot';
                                    dot.style.backgroundColor = v.colorHex || '#141216';
                                    label.appendChild(dot);
                                }
                                var txt = document.createElement('span');
                                txt.textContent = hasMultipleColors && v.colorName
                                    ? ((v.size || 'M') + ' · ' + v.colorName)
                                    : (v.size || 'M');
                                label.appendChild(txt);

                                wrap.appendChild(radio);
                                wrap.appendChild(label);
                                sizeWrap.appendChild(wrap);
                                if (radio.checked) syncQuickViewSelection(radio, p.price);
                            });
                        } else {
                            (p.sizes || ['M', 'L', 'XL']).forEach(function (sz, idx) {
                                var wrap = document.createElement('div');
                                var radio = document.createElement('input');
                                radio.type = 'radio';
                                radio.name = 'qvSize';
                                radio.id = 'qvSize_' + idx;
                                radio.value = sz;
                                radio.setAttribute('data-stock', String(p.stock || 0));
                                radio.setAttribute('data-price', String(p.price || 0));
                                if (idx === 0) radio.checked = true;
                                radio.addEventListener('change', function () {
                                    if (radio.checked) syncQuickViewSelection(radio, p.price);
                                });

                                var label = document.createElement('label');
                                label.htmlFor = 'qvSize_' + idx;
                                label.textContent = sz;

                                wrap.appendChild(radio);
                                wrap.appendChild(label);
                                sizeWrap.appendChild(wrap);
                                if (radio.checked) syncQuickViewSelection(radio, p.price);
                            });
                        }
                    } else if (addBtn) {
                        addBtn.disabled = !p.stock || p.stock <= 0;
                        addBtn.textContent = (!p.stock || p.stock <= 0) ? 'Hết hàng' : 'Thêm vào giỏ hàng';
                    }
                    if (typeof bootstrap !== 'undefined') {
                        bootstrap.Modal.getOrCreateInstance(modalEl).show();
                    }
                })
                .catch(function () {
                    toast('Không tải được thông tin sản phẩm.', 'warn');
                });
        });

        if (addBtn) {
            addBtn.addEventListener('click', function () {
                if (!currentProductId) return;
                var checkedSize = sizeWrap ? sizeWrap.querySelector('input[name="qvSize"]:checked') : null;
                var size = checkedSize ? checkedSize.value : (currentSize || 'M');
                var variantId = checkedSize ? (checkedSize.getAttribute('data-variant-id') || null) : currentVariantId;
                var qty = qtyInput ? Number(qtyInput.value || 1) : 1;
                addToCartAjax(currentProductId, size, qty, variantId, { skipOpenDrawer: true }).then(function (payload) {
                    if (!payload || payload.status === 'OUT_OF_STOCK' || payload.status === 'INVALID'
                        || typeof bootstrap === 'undefined') {
                        return;
                    }
                    var drawerEl = document.getElementById('smCartDrawer');
                    if (modalEl.classList.contains('show')) {
                        if (drawerEl) {
                            modalEl.addEventListener('hidden.bs.modal', function () {
                                bootstrap.Offcanvas.getOrCreateInstance(drawerEl).show();
                            }, { once: true });
                        }
                        bootstrap.Modal.getOrCreateInstance(modalEl).hide();
                    } else if (drawerEl) {
                        bootstrap.Offcanvas.getOrCreateInstance(drawerEl).show();
                    }
                });
            });
        }
    }

    function initAjaxCartForms() {
        document.addEventListener('submit', function (e) {
            var form = e.target;
            if (!(form instanceof HTMLFormElement) || !form.hasAttribute('data-ajax-cart-form')) return;
            var submitter = e.submitter;
            if (submitter && submitter.name === 'buyNow') return;

            e.preventDefault();
            var productIdInput = form.querySelector('input[name="productId"]');
            var variantIdInput = form.querySelector('input[name="variantId"]');
            var qtyInput = form.querySelector('input[name="quantity"]');
            var sizeChecked = form.querySelector('input[name="size"]:checked');
            var sizeHidden = form.querySelector('input[name="size"][type="hidden"]');

            var productId = productIdInput ? productIdInput.value : null;
            var variantId = variantIdInput && variantIdInput.value ? variantIdInput.value : null;
            var qty = qtyInput ? Number(qtyInput.value || 1) : 1;
            var size = sizeChecked ? sizeChecked.value : (sizeHidden ? sizeHidden.value : null);

            if (productId) {
                addToCartAjax(productId, size, qty, variantId);
            }
        });

        document.querySelectorAll('[data-open-cart-drawer]').forEach(function (btn) {
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                openCartDrawer();
            });
        });
    }

    function initWishlistToggle() {
        document.addEventListener('click', function (e) {
            var btn = e.target.closest('[data-wishlist-toggle]');
            if (!btn) return;
            e.preventDefault();
            var productId = btn.getAttribute('data-wishlist-toggle');
            if (!productId) return;

            fetch('/api/wishlist/toggle/' + encodeURIComponent(productId), {
                method: 'POST',
                headers: getCsrfHeaders()
            })
                .then(function (r) {
                    return parseApiJsonResponse(r, 'Vui lòng đăng nhập để lưu sản phẩm yêu thích.');
                })
                .then(function (data) {
                    if (!data) return;
                    var targets = document.querySelectorAll('[data-wishlist-toggle="' + productId + '"]');
                    if (!targets.length) targets = [btn];
                    targets.forEach(function (targetBtn) {
                        var svgIcon = targetBtn.querySelector('svg[data-wishlist-icon]');
                        var label = targetBtn.querySelector('[data-wishlist-label]');
                        if (data.inWishlist) {
                            targetBtn.classList.add('is-active');
                            targetBtn.setAttribute('aria-pressed', 'true');
                            if (svgIcon) { svgIcon.setAttribute('fill', 'currentColor'); }
                            if (label) { label.textContent = 'Đã thích'; }
                        } else {
                            targetBtn.classList.remove('is-active');
                            targetBtn.setAttribute('aria-pressed', 'false');
                            if (svgIcon) { svgIcon.setAttribute('fill', 'none'); }
                            if (label) { label.textContent = 'Yêu thích'; }
                        }
                    });
                    toast(data.message || 'Đã cập nhật danh sách yêu thích.');
                })
                .catch(function () {});
        });
    }

    function initCheckoutVoucher() {
        var applyBtn = document.getElementById('smApplyVoucherBtn');
        var codeInput = document.getElementById('voucherCode');
        var subtotalEl = document.getElementById('smCheckoutSubtotal');
        var feedbackEl = document.getElementById('smVoucherFeedback');
        var discountRow = document.getElementById('smCheckoutDiscountRow');
        var discountAmt = document.getElementById('smCheckoutDiscountAmount');
        var shippingEl = document.getElementById('smCheckoutShippingFee');
        var finalTotalEl = document.getElementById('smCheckoutFinalTotal');
        if (!applyBtn || !codeInput || !subtotalEl) return;

        function applyCode(codeVal) {
            var subtotal = Number(subtotalEl.dataset.subtotal || 0);
            fetch('/api/vouchers/validate?code=' + encodeURIComponent(codeVal) + '&subtotal=' + encodeURIComponent(subtotal))
                .then(function (r) { return r.json(); })
                .then(function (res) {
                    if (feedbackEl) {
                        feedbackEl.textContent = res.message || '';
                        feedbackEl.className = res.valid ? 'small mt-1 text-success fw-semibold' : 'small mt-1 text-danger';
                    }
                    if (discountRow && discountAmt) {
                        if (res.valid && res.discountAmount > 0) {
                            discountRow.classList.remove('d-none');
                            discountAmt.textContent = '-' + formatVnd(res.discountAmount);
                        } else {
                            discountRow.classList.add('d-none');
                        }
                    }
                    if (shippingEl) {
                        shippingEl.textContent = res.shippingFee === 0 ? 'Miễn phí' : formatVnd(res.shippingFee);
                    }
                    if (finalTotalEl) {
                        finalTotalEl.textContent = formatVnd(res.finalTotal);
                    }
                })
                .catch(function () {});
        }

        applyBtn.addEventListener('click', function () {
            applyCode(codeInput.value.trim());
        });

        document.querySelectorAll('[data-voucher-chip]').forEach(function (chip) {
            chip.addEventListener('click', function () {
                var c = chip.getAttribute('data-voucher-chip') || '';
                codeInput.value = c;
                applyCode(c);
            });
        });

        if (codeInput.value && codeInput.value.trim().length > 0) {
            applyCode(codeInput.value.trim());
        }
    }

    function initCopyVoucherButtons() {
        document.addEventListener('click', function (e) {
            var btn = e.target.closest('[data-copy-code]');
            if (!btn) return;
            var code = btn.getAttribute('data-copy-code');
            if (!code) return;
            if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(code).then(function () {
                    toast('Đã sao chép: ' + code);
                }).catch(function () {
                    toast('Nội dung: ' + code);
                });
            } else {
                toast('Nội dung: ' + code);
            }
        });
    }

    function initThemeSwitcher() {
        var mediaQuery = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;
        var LABELS = { light: 'Sáng', dark: 'Tối', system: 'Hệ thống' };
        var ICON_PATHS = {
            light: 'M12 8a4 4 0 1 0 0 8a4 4 0 0 0 0-8z|M12 2v2|M12 20v2|m4.93 4.93 1.41 1.41|m17.66 17.66 1.41 1.41|M2 12h2|M20 12h2|m6.34 17.66-1.41 1.41|m19.07 4.93-1.41 1.41',
            dark: 'M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z',
            system: 'M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z|M12 18a6 6 0 0 0 0-12v12z'
        };

        function getStoredMode() {
            try {
                var saved = localStorage.getItem('simmen-theme');
                return (saved === 'dark' || saved === 'light' || saved === 'system') ? saved : 'light';
            } catch (e) {
                return 'light';
            }
        }

        function applyTheme(mode, persist) {
            var safeMode = (mode === 'dark' || mode === 'light' || mode === 'system') ? mode : 'light';
            if (persist) {
                try {
                    localStorage.setItem('simmen-theme', safeMode);
                } catch (e) {}
            }
            var resolved = safeMode === 'system'
                ? (mediaQuery && mediaQuery.matches ? 'dark' : 'light')
                : safeMode;

            var root = document.documentElement;
            root.dataset.theme = resolved;
            root.dataset.bsTheme = resolved;
            root.dataset.themeMode = safeMode;

            var csMeta = document.querySelector('meta[name="color-scheme"]');
            if (csMeta) {
                csMeta.content = safeMode === 'system' ? 'light dark' : resolved;
            }

            var currentIcon = document.querySelector('[data-theme-current-icon]');
            if (currentIcon && currentIcon.tagName && currentIcon.tagName.toLowerCase() === 'svg') {
                var replacementSvg = createLucideSvg(ICON_PATHS[safeMode] || ICON_PATHS.light, 16);
                while (currentIcon.firstChild) {
                    currentIcon.removeChild(currentIcon.firstChild);
                }
                while (replacementSvg.firstChild) {
                    currentIcon.appendChild(replacementSvg.firstChild);
                }
            }
            var currentLabel = document.querySelector('[data-theme-current-label]');
            if (currentLabel) {
                currentLabel.textContent = LABELS[safeMode] || 'Sáng';
            }

            document.querySelectorAll('[data-theme-check]').forEach(function (el) {
                el.classList.toggle('d-none', el.getAttribute('data-theme-check') !== safeMode);
            });

            document.querySelectorAll('.sm-theme-pill-btn[data-theme-set]').forEach(function (btn) {
                var active = btn.getAttribute('data-theme-set') === safeMode;
                btn.classList.toggle('is-active', active);
                btn.setAttribute('aria-pressed', active ? 'true' : 'false');
            });
        }

        applyTheme(getStoredMode(), false);

        document.addEventListener('click', function (e) {
            var btn = e.target.closest('[data-theme-set]');
            if (!btn) return;
            var targetMode = btn.getAttribute('data-theme-set');
            applyTheme(targetMode, true);
        });

        if (mediaQuery) {
            var onSystemChange = function () {
                if (getStoredMode() === 'system') {
                    applyTheme('system', false);
                }
            };
            if (typeof mediaQuery.addEventListener === 'function') {
                mediaQuery.addEventListener('change', onSystemChange);
            } else if (typeof mediaQuery.addListener === 'function') {
                mediaQuery.addListener(onSystemChange);
            }
        }

        window.addEventListener('storage', function (e) {
            if (e.key === 'simmen-theme') {
                applyTheme(getStoredMode(), false);
            }
        });
    }

    window.SimmenUI = {
        toast: toast,
        openCartDrawer: openCartDrawer,
        addToCartAjax: addToCartAjax,
        formatVnd: formatVnd,
        getCsrfHeaders: getCsrfHeaders
    };

    function initProductDetailGalleryAndVariants() {
        var mainImg = document.getElementById('smDetailMainImage');
        var thumbs = document.querySelectorAll('[data-gallery-thumb]');
        if (mainImg && thumbs.length > 0) {
            thumbs.forEach(function (thumb) {
                thumb.addEventListener('click', function () {
                    var src = thumb.getAttribute('data-src');
                    var alt = thumb.getAttribute('data-alt');
                    if (src) mainImg.src = src;
                    if (alt) mainImg.alt = alt;
                    thumbs.forEach(function (t) {
                        t.classList.remove('is-active');
                        t.setAttribute('aria-pressed', 'false');
                    });
                    thumb.classList.add('is-active');
                    thumb.setAttribute('aria-pressed', 'true');
                });
            });
        }

        var variantInput = document.getElementById('smSelectedVariantId');
        var skuEl = document.getElementById('smVariantSku');
        var priceEl = document.getElementById('smDetailPrice');
        var stickyPriceEl = document.getElementById('smStickyDetailPrice');
        var stockBadgeEl = document.getElementById('smDetailStockBadge');
        var qtyInput = document.getElementById('qtyInput');
        var variantRadios = document.querySelectorAll('[data-variant-radio]');

        if (variantRadios.length > 0) {
            function syncSelectedVariant(radio) {
                if (!radio) return;
                var vId = radio.getAttribute('data-variant-id') || '';
                var sku = radio.getAttribute('data-sku') || '';
                var color = radio.getAttribute('data-color') || '';
                var stock = Number(radio.getAttribute('data-stock') || 0);
                var price = Number(radio.getAttribute('data-price') || 0);

                if (variantInput) variantInput.value = vId;
                if (skuEl) {
                    skuEl.textContent = sku ? ('SKU: ' + sku + (color && color !== 'Mặc định' ? ' · ' + color : '')) : '';
                }
                if (priceEl && price > 0) {
                    priceEl.textContent = formatVnd(price);
                }
                if (stickyPriceEl && price > 0) {
                    stickyPriceEl.textContent = formatVnd(price);
                }
                if (stockBadgeEl) {
                    if (stock <= 0) {
                        stockBadgeEl.className = 'badge bg-secondary';
                        stockBadgeEl.textContent = 'Hết size này';
                    } else if (stock <= 5) {
                        stockBadgeEl.className = 'badge sm-badge-gold';
                        stockBadgeEl.textContent = 'Còn ' + stock + ' sản phẩm cho size này';
                    } else {
                        stockBadgeEl.className = 'badge sm-badge-stock-ok';
                        stockBadgeEl.textContent = 'Còn hàng (' + stock + ' sản phẩm cho size này)';
                    }
                }
                if (qtyInput) {
                    qtyInput.max = String(Math.max(1, stock));
                    if (Number(qtyInput.value || 1) > stock && stock > 0) {
                        qtyInput.value = String(stock);
                    }
                }
            }

            variantRadios.forEach(function (radio) {
                radio.addEventListener('change', function () {
                    if (radio.checked) syncSelectedVariant(radio);
                });
                if (radio.checked) {
                    syncSelectedVariant(radio);
                }
            });
        }
    }

    function initOnlinePaymentMonitor() {
        var root = document.querySelector('[data-payment-page]');
        if (!root) return;

        var countdownEl = root.querySelector('[data-payment-countdown]');
        var expiredBanner = root.querySelector('[data-payment-expired-banner]');
        var qrPanel = root.querySelector('[data-payment-qr-panel]');
        var vnpayLink = root.querySelector('[data-vnpay-link]');
        var sandboxBtn = root.querySelector('[data-sandbox-confirm-btn]');
        var expiresAtMs = Number(root.getAttribute('data-expires-at') || 0);
        var pollUrl = root.getAttribute('data-payment-poll-url');
        var orderDetailUrl = root.getAttribute('data-order-detail-url');
        var countdownTimer = null;

        function renderCountdown() {
            if (!countdownEl || !expiresAtMs) return;
            var diffSec = Math.max(0, Math.floor((expiresAtMs - Date.now()) / 1000));
            if (diffSec <= 0) {
                countdownEl.textContent = 'Đã hết hạn';
                countdownEl.classList.add('text-danger');
                if (expiredBanner) {
                    expiredBanner.classList.remove('d-none');
                    expiredBanner.classList.add('d-flex');
                }
                if (qrPanel) {
                    qrPanel.classList.add('d-none');
                }
                if (vnpayLink) {
                    vnpayLink.classList.add('disabled');
                    vnpayLink.setAttribute('aria-disabled', 'true');
                    vnpayLink.setAttribute('tabindex', '-1');
                    vnpayLink.removeAttribute('href');
                }
                if (sandboxBtn) {
                    sandboxBtn.disabled = true;
                    sandboxBtn.setAttribute('aria-disabled', 'true');
                }
                if (countdownTimer) {
                    clearInterval(countdownTimer);
                    countdownTimer = null;
                }
                return;
            }
            var mins = Math.floor(diffSec / 60);
            var secs = diffSec % 60;
            countdownEl.textContent = String(mins).padStart(2, '0') + ':' + String(secs).padStart(2, '0');
        }

        if (expiresAtMs > 0) {
            renderCountdown();
            if (expiresAtMs > Date.now()) {
                countdownTimer = setInterval(renderCountdown, 1000);
            }
        }

        if (pollUrl && root.getAttribute('data-payment-status') === 'PENDING') {
            var pollTimer = setInterval(function () {
                fetch(pollUrl, { headers: { 'Accept': 'application/json' } })
                    .then(function (r) { return r.ok ? r.json() : null; })
                    .then(function (data) {
                        if (!data || !data.paymentStatus) return;
                        if (data.paymentStatus === 'PAID') {
                            clearInterval(pollTimer);
                            toast('Thanh toán thành công! Đang chuyển tới chi tiết đơn hàng.', 'ok');
                            if (orderDetailUrl) window.location.href = orderDetailUrl + '?msg=payment_success';
                        } else if (data.paymentStatus === 'EXPIRED' || data.paymentStatus === 'FAILED') {
                            clearInterval(pollTimer);
                            if (orderDetailUrl) window.location.href = orderDetailUrl;
                        }
                    })
                    .catch(function () {});
            }, 5000);
        }
    }

    function initCheckoutSubmitLock() {
        var form = document.querySelector('form[data-checkout-form]');
        if (!form) return;
        var submitBtn = form.querySelector('[data-checkout-submit]');
        var initialHtml = submitBtn ? submitBtn.innerHTML : '';

        form.addEventListener('submit', function (e) {
            if (form.dataset.submitting === 'true') {
                e.preventDefault();
                return;
            }
            if (typeof form.checkValidity === 'function' && !form.checkValidity()) {
                return;
            }
            form.dataset.submitting = 'true';
            if (submitBtn) {
                submitBtn.disabled = true;
                submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý đơn hàng...';
            }
        });

        window.addEventListener('pageshow', function (event) {
            if (event.persisted) {
                form.dataset.submitting = 'false';
                if (submitBtn) {
                    submitBtn.disabled = false;
                    submitBtn.innerHTML = initialHtml;
                }
            }
        });
    }

    function initCspDataBindings() {
        document.addEventListener('click', function (e) {
            var refreshBtn = e.target.closest('[data-captcha-refresh]');
            if (refreshBtn) {
                var targetId = refreshBtn.getAttribute('data-captcha-refresh');
                var img = targetId ? document.getElementById(targetId) : null;
                if (img) {
                    img.src = '/captcha/image?t=' + Date.now();
                }
                return;
            }
            var printBtn = e.target.closest('[data-print-page]');
            if (printBtn) {
                window.print();
            }
        });

        document.querySelectorAll('[data-auto-submit]').forEach(function (el) {
            el.addEventListener('change', function () {
                if (el.form) {
                    el.form.submit();
                }
            });
        });

        var imageInput = document.getElementById('imageFile');
        var imagePreview = document.getElementById('imagePreview');
        if (imageInput && imagePreview) {
            var activePreviewObjectUrl = null;
            imageInput.addEventListener('change', function () {
                var file = this.files && this.files[0];
                if (file && file.type && file.type.startsWith('image/')) {
                    if (activePreviewObjectUrl) {
                        URL.revokeObjectURL(activePreviewObjectUrl);
                    }
                    activePreviewObjectUrl = URL.createObjectURL(file);
                    imagePreview.src = activePreviewObjectUrl;
                }
            });
            window.addEventListener('pagehide', function () {
                if (activePreviewObjectUrl) {
                    URL.revokeObjectURL(activePreviewObjectUrl);
                    activePreviewObjectUrl = null;
                }
            });
        }
    }

    function initCartPageStepper() {
        var table = document.querySelector('.sm-cart-stacked');
        if (!table) return;

        function syncCartRowAjax(form) {
            var keyInput = form.querySelector('input[name="key"]');
            var qtyInput = form.querySelector('input[name="quantity"]');
            if (!keyInput || !qtyInput) return;

            var max = Number(qtyInput.getAttribute('max') || 999);
            var desired = Math.max(1, Math.min(max, Number(qtyInput.value || 1)));
            qtyInput.value = String(desired);

            var body = new URLSearchParams();
            body.set('key', keyInput.value);
            body.set('quantity', String(desired));

            fetch('/api/cart/update', {
                method: 'POST',
                headers: getCsrfHeaders(),
                body: body
            })
                .then(function (r) { return parseApiJsonResponse(r); })
                .then(function (payload) {
                    if (!payload) return;
                    renderCartDrawer(payload);
                    syncCartPageFromPayload(payload);
                    toast(payload.message || 'Đã cập nhật số lượng.', payload.status === 'CAPPED_TO_STOCK' ? 'warn' : 'success');
                })
                .catch(function () {});
        }

        table.addEventListener('click', function (e) {
            var stepBtn = e.target.closest('[data-cart-step]');
            if (!stepBtn) return;
            var form = stepBtn.closest('form[data-cart-row-form]');
            var qtyInput = form ? form.querySelector('input[name="quantity"]') : null;
            if (!form || !qtyInput) return;

            var delta = Number(stepBtn.getAttribute('data-cart-step') || 0);
            var min = Number(qtyInput.getAttribute('min') || 1);
            var max = Number(qtyInput.getAttribute('max') || 999);
            var next = Math.max(min, Math.min(max, Number(qtyInput.value || 1) + delta));
            if (next !== Number(qtyInput.value)) {
                qtyInput.value = String(next);
                syncCartRowAjax(form);
            }
        });

        table.addEventListener('submit', function (e) {
            var form = e.target.closest('form[data-cart-row-form]');
            if (!form) return;
            e.preventDefault();
            syncCartRowAjax(form);
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        initThemeSwitcher();
        initConfirmModal();
        initLiveSearch();
        initQuickViewModal();
        initAjaxCartForms();
        initWishlistToggle();
        initCheckoutVoucher();
        initCheckoutSubmitLock();
        initCopyVoucherButtons();
        initProductDetailGalleryAndVariants();
        initOnlinePaymentMonitor();
        initCspDataBindings();
        initCartPageStepper();
    });
})();
