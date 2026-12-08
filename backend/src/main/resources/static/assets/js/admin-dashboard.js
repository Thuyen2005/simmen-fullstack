(function () {
    'use strict';

    function readCssVar(styles, name, fallback) {
        var value = styles.getPropertyValue(name);
        return value ? value.trim() : fallback;
    }

    function getChartTheme() {
        var root = document.documentElement;
        var isDark = root.getAttribute('data-theme') === 'dark';
        var styles = window.getComputedStyle(root);
        return {
            isDark: isDark,
            textColor: readCssVar(styles, '--sm-text', isDark ? '#F5F1EC' : '#141216'),
            mutedColor: readCssVar(styles, '--sm-muted', isDark ? '#B7AEA6' : '#5F5954'),
            gridColor: readCssVar(styles, '--sm-border', isDark ? '#2B262B' : '#E7E1DA'),
            surfaceColor: readCssVar(styles, '--sm-surface', isDark ? '#181519' : '#FFFFFF'),
            orderLineColor: isDark ? '#FF6B35' : '#111827',
            tooltipBg: isDark ? '#201C22' : '#141216',
            tooltipText: '#F5F1EC',
            tooltipBorder: isDark ? '#3A333A' : '#2B262B'
        };
    }

    function buildTooltipTheme(theme) {
        return {
            backgroundColor: theme.tooltipBg,
            titleColor: theme.tooltipText,
            bodyColor: theme.tooltipText,
            borderColor: theme.tooltipBorder,
            borderWidth: 1
        };
    }

    document.addEventListener('DOMContentLoaded', function () {
        var canvas = document.getElementById('revenueChart');
        if (!canvas || typeof Chart === 'undefined') return;

        var nodes = document.querySelectorAll('#revenueDataStore .revenue-point');
        var labels = [];
        var revenues = [];
        var orders = [];
        nodes.forEach(function (el) {
            labels.push(el.dataset.date || '');
            revenues.push(Number(el.dataset.revenue || 0));
            orders.push(Number(el.dataset.orders || 0));
        });

        var initialTheme = getChartTheme();

        var revenueChart = new Chart(canvas, {
            type: 'bar',
            data: {
                labels: labels,
                datasets: [
                    {
                        label: 'Doanh thu (đ)',
                        data: revenues,
                        backgroundColor: 'rgba(197, 160, 89, 0.85)',
                        borderColor: '#b08b43',
                        borderWidth: 1,
                        borderRadius: 6,
                        yAxisID: 'y'
                    },
                    {
                        label: 'Số đơn hoàn thành',
                        data: orders,
                        type: 'line',
                        borderColor: initialTheme.orderLineColor,
                        backgroundColor: initialTheme.orderLineColor,
                        tension: 0.3,
                        yAxisID: 'y1'
                    }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        labels: { color: initialTheme.textColor }
                    },
                    tooltip: buildTooltipTheme(initialTheme)
                },
                scales: {
                    x: {
                        ticks: { color: initialTheme.mutedColor },
                        grid: { color: initialTheme.gridColor }
                    },
                    y: {
                        beginAtZero: true,
                        grid: { color: initialTheme.gridColor },
                        ticks: {
                            color: initialTheme.mutedColor,
                            callback: function (value) {
                                return Number(value).toLocaleString('vi-VN') + 'đ';
                            }
                        }
                    },
                    y1: {
                        beginAtZero: true,
                        position: 'right',
                        grid: { drawOnChartArea: false },
                        ticks: {
                            stepSize: 1,
                            color: initialTheme.mutedColor
                        }
                    }
                }
            }
        });

        var statusCanvas = document.getElementById('orderStatusChart');
        var statusStore = document.getElementById('orderStatusStore');
        var orderStatusChart = null;
        if (statusCanvas && statusStore) {
            orderStatusChart = new Chart(statusCanvas, {
                type: 'doughnut',
                data: {
                    labels: ['Chờ xác nhận', 'Đang giao', 'Hoàn thành', 'Đã hủy'],
                    datasets: [{
                        data: [
                            Number(statusStore.dataset.pending || 0),
                            Number(statusStore.dataset.shipping || 0),
                            Number(statusStore.dataset.completed || 0),
                            Number(statusStore.dataset.cancelled || 0)
                        ],
                        backgroundColor: ['#f59e0b', '#3b82f6', '#10b981', '#ef4444'],
                        borderWidth: 2,
                        borderColor: initialTheme.surfaceColor
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: {
                            position: 'bottom',
                            labels: { color: initialTheme.textColor }
                        },
                        tooltip: buildTooltipTheme(initialTheme)
                    }
                }
            });
        }

        function applyChartTheme() {
            var theme = getChartTheme();
            var tooltipTheme = buildTooltipTheme(theme);

            revenueChart.data.datasets[1].borderColor = theme.orderLineColor;
            revenueChart.data.datasets[1].backgroundColor = theme.orderLineColor;
            revenueChart.options.plugins.legend.labels.color = theme.textColor;
            revenueChart.options.plugins.tooltip = tooltipTheme;
            revenueChart.options.scales.x.ticks.color = theme.mutedColor;
            revenueChart.options.scales.x.grid.color = theme.gridColor;
            revenueChart.options.scales.y.ticks.color = theme.mutedColor;
            revenueChart.options.scales.y.grid.color = theme.gridColor;
            revenueChart.options.scales.y1.ticks.color = theme.mutedColor;
            revenueChart.update('none');

            if (orderStatusChart) {
                orderStatusChart.data.datasets[0].borderColor = theme.surfaceColor;
                orderStatusChart.options.plugins.legend.labels.color = theme.textColor;
                orderStatusChart.options.plugins.tooltip = tooltipTheme;
                orderStatusChart.update('none');
            }
        }

        if (typeof MutationObserver !== 'undefined') {
            var observer = new MutationObserver(function (mutations) {
                for (var i = 0; i < mutations.length; i++) {
                    if (mutations[i].attributeName === 'data-theme') {
                        applyChartTheme();
                        break;
                    }
                }
            });
            observer.observe(document.documentElement, {
                attributes: true,
                attributeFilter: ['data-theme']
            });
        }
    });
})();
