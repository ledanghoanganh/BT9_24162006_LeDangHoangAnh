(function () {
    'use strict';

    // 1. Theme Toggle (Light / Cinema Dark)
    function syncThemeButtons(theme) {
        const isDark = theme === 'dark';
        document.querySelectorAll('[data-vh-theme-toggle]').forEach(function (btn) {
            btn.setAttribute('aria-pressed', String(isDark));
            btn.setAttribute('title', isDark ? 'Chuyển sang giao diện Sáng' : 'Chuyển sang giao diện Tối');
            const icon = btn.querySelector('i');
            if (icon) {
                icon.className = isDark ? 'fa fa-sun' : 'fa fa-moon';
            }
        });
    }

    document.addEventListener('click', function (e) {
        const toggleBtn = e.target.closest('[data-vh-theme-toggle]');
        if (!toggleBtn) return;
        const current = document.documentElement.dataset.theme === 'dark' ? 'dark' : 'light';
        const next = current === 'dark' ? 'light' : 'dark';
        document.documentElement.dataset.theme = next;
        try {
            localStorage.setItem('vh-theme', next);
        } catch (err) {
            // ignore storage errors
        }
        syncThemeButtons(next);
    });

    // 2. Password Visibility Toggle
    document.addEventListener('click', function (e) {
        const btn = e.target.closest('[data-vh-toggle-password]');
        if (!btn) return;
        const targetId = btn.getAttribute('data-vh-toggle-password');
        const input = targetId ? document.getElementById(targetId) : btn.closest('.input-group')?.querySelector('input');
        if (!input) return;
        const isPassword = input.type === 'password';
        input.type = isPassword ? 'text' : 'password';
        btn.setAttribute('aria-pressed', String(isPassword));
        btn.setAttribute('aria-label', isPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
        const icon = btn.querySelector('i');
        if (icon) {
            icon.className = isPassword ? 'fa fa-eye-slash' : 'fa fa-eye';
        }
    });

    // 3. Global Delete Confirmation Modal
    let lastTriggerElement = null;
    document.addEventListener('click', function (e) {
        const trigger = e.target.closest('[data-vh-confirm]');
        if (!trigger) return;
        const modalEl = document.getElementById('vhConfirmModal');
        if (!modalEl || typeof bootstrap === 'undefined') return;

        e.preventDefault();
        lastTriggerElement = trigger;

        const message = trigger.getAttribute('data-vh-confirm') || 'Bạn có chắc chắn muốn thực hiện thao tác này?';
        const href = trigger.getAttribute('href') || '#';
        const msgEl = document.getElementById('vhConfirmMessage');
        const yesBtn = document.getElementById('vhConfirmYesBtn');
        if (msgEl) msgEl.textContent = message;
        if (yesBtn) yesBtn.setAttribute('href', href);

        bootstrap.Modal.getOrCreateInstance(modalEl).show();
    });

    document.addEventListener('hidden.bs.modal', function (e) {
        if (e.target && e.target.id === 'vhConfirmModal' && lastTriggerElement) {
            lastTriggerElement.focus();
            lastTriggerElement = null;
        }
    });

    // 4. Form Submit Loading State (skip GET search forms)
    document.addEventListener('submit', function (e) {
        const form = e.target;
        if (!(form instanceof HTMLFormElement)) return;
        const method = (form.getAttribute('method') || 'get').toLowerCase();
        if (method === 'get') return;
        if (!form.checkValidity()) return;

        const submitBtn = form.querySelector('button[type="submit"]:not([data-no-loading])');
        if (!submitBtn || submitBtn.disabled) return;
        submitBtn.disabled = true;
        const label = submitBtn.innerHTML;
        submitBtn.dataset.originalHtml = label;
        submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
    });

    // 5. Live Thumbnail & YouTube Preview
    function extractYoutubeId(url) {
        if (!url) return null;
        const match = url.match(/(?:youtube\.com\/(?:watch\?v=|embed\/|shorts\/)|youtu\.be\/)([A-Za-z0-9_-]{11})/);
        return match ? match[1] : null;
    }

    function updateLivePreview(form) {
        const previewImg = form.querySelector('[data-vh-preview-img]');
        const previewTitle = form.querySelector('[data-vh-preview-title]');
        const titleInput = form.querySelector('input[name="title"]');
        const posterUrlInput = form.querySelector('input[name="posterUrl"], input[name="images"], input[name="avatarUrl"]');
        const videoUrlInput = form.querySelector('input[name="videoPathUrl"]');

        if (previewTitle && titleInput) {
            previewTitle.textContent = titleInput.value.trim() || 'Tiêu đề xem trước';
        }
        if (previewImg) {
            if (posterUrlInput && posterUrlInput.value.trim()) {
                previewImg.src = posterUrlInput.value.trim();
            } else if (videoUrlInput && videoUrlInput.value.trim()) {
                const ytId = extractYoutubeId(videoUrlInput.value.trim());
                if (ytId) {
                    previewImg.src = 'https://img.youtube.com/vi/' + ytId + '/hqdefault.jpg';
                }
            }
        }
    }

    document.addEventListener('input', function (e) {
        const form = e.target.closest('form[data-vh-live-preview]');
        if (form) updateLivePreview(form);
    });

    document.addEventListener('change', function (e) {
        const input = e.target;
        if (!(input instanceof HTMLInputElement) || input.type !== 'file') return;
        const form = input.closest('form[data-vh-live-preview]');
        if (!form || !input.files || !input.files[0]) return;
        const previewImg = form.querySelector('[data-vh-preview-img]');
        if (!previewImg) return;
        const reader = new FileReader();
        reader.onload = function (ev) {
            if (ev.target && typeof ev.target.result === 'string') {
                previewImg.src = ev.target.result;
            }
        };
        reader.readAsDataURL(input.files[0]);
    });

    // 6. Copy URL Toast
    function showToast(message) {
        const container = document.getElementById('vhToastContainer');
        if (!container || typeof bootstrap === 'undefined') return;
        const toastEl = document.createElement('div');
        toastEl.className = 'toast align-items-center border-0 shadow-lg';
        toastEl.setAttribute('role', 'status');
        toastEl.setAttribute('aria-live', 'polite');
        toastEl.innerHTML =
            '<div class="d-flex">' +
            '  <div class="toast-body fw-medium"><i class="fa fa-check-circle text-success me-2" aria-hidden="true"></i>' + message + '</div>' +
            '  <button type="button" class="btn-close me-2 m-auto" data-bs-dismiss="toast" aria-label="Đóng thông báo"></button>' +
            '</div>';
        container.appendChild(toastEl);
        const toast = bootstrap.Toast.getOrCreateInstance(toastEl, { delay: 2600 });
        toast.show();
        toastEl.addEventListener('hidden.bs.toast', function () {
            toastEl.remove();
        });
    }

    document.addEventListener('click', function (e) {
        const copyBtn = e.target.closest('[data-vh-copy-url]');
        if (!copyBtn) return;
        const url = window.location.href;
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(url).then(function () {
                showToast('Đã sao chép liên kết video!');
            });
        } else {
            showToast('Liên kết: ' + url);
        }
    });

    document.addEventListener('DOMContentLoaded', function () {
        const current = document.documentElement.dataset.theme === 'dark' ? 'dark' : 'light';
        syncThemeButtons(current);
    });
})();
