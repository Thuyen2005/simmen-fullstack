(function () {
    'use strict';

    document.documentElement.classList.add('js-motion-ready');
    window.__simmenLenis = null;

    function scrollToTarget(target) {
        if (window.__simmenLenis) {
            window.__simmenLenis.scrollTo(target, { duration: 0.9 });
        } else if (typeof target === 'number') {
            window.scrollTo({ top: target, behavior: 'smooth' });
        } else if (target && typeof target.scrollIntoView === 'function') {
            target.scrollIntoView({ behavior: 'smooth' });
        }
    }

    function initNavbarScroll() {
        var navbar = document.querySelector('.simmen-navbar');
        var backToTop = document.getElementById('simmenBackToTop');

        function onScroll() {
            var y = window.scrollY || window.pageYOffset || 0;
            if (navbar) {
                navbar.classList.toggle('scrolled', y > 24);
            }
            if (backToTop) {
                backToTop.classList.toggle('is-visible', y > 320);
            }
        }

        window.addEventListener('scroll', onScroll, { passive: true });
        onScroll();

        if (backToTop) {
            backToTop.addEventListener('click', function () {
                scrollToTarget(0);
            });
        }

        document.querySelectorAll('a[href^="#"]').forEach(function (anchor) {
            var href = anchor.getAttribute('href');
            if (!href || href === '#' || href === '#main-content' || anchor.hasAttribute('data-bs-toggle')) {
                return;
            }
            anchor.addEventListener('click', function (e) {
                var el = document.querySelector(href);
                if (el && window.__simmenLenis) {
                    e.preventDefault();
                    scrollToTarget(el);
                }
            });
        });
    }

    function initScrollRevealFallback() {
        var nodes = document.querySelectorAll('.reveal-up');
        if (!nodes.length) return;

        function revealAll() {
            nodes.forEach(function (el) {
                el.classList.add('is-visible');
            });
        }

        if (window.matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) {
            revealAll();
            return;
        }

        var observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add('is-visible');
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.08, rootMargin: '0px 0px -24px 0px' });

        nodes.forEach(function (el, index) {
            if (!el.style.transitionDelay) {
                el.style.transitionDelay = Math.min((index % 6) * 55, 280) + 'ms';
            }
            observer.observe(el);
        });

        setTimeout(revealAll, 800);
    }

    function animateHeroSlide(slideEl) {
        if (!slideEl || !window.gsap || typeof window.gsap.fromTo !== 'function') return;
        var targets = slideEl.querySelectorAll('h1, h2, .lead, .btn, .hero-showcase-img');
        if (!targets.length) return;
        window.gsap.fromTo(
            targets,
            { y: 16, autoAlpha: 0 },
            {
                y: 0,
                autoAlpha: 1,
                duration: 0.55,
                stagger: 0.055,
                ease: 'power3.out',
                overwrite: true,
                clearProps: 'transform,opacity,visibility'
            }
        );
    }

    function pauseHeroCarouselIfReducedMotion() {
        var carousel = document.getElementById('simmenHeroCarousel');
        if (!carousel) return;
        if (window.matchMedia('(prefers-reduced-motion: reduce)').matches
                && window.bootstrap && window.bootstrap.Carousel) {
            var instance = window.bootstrap.Carousel.getOrCreateInstance(carousel, {
                ride: false,
                interval: false
            });
            instance.pause();
        }
    }

    function initGsapAndLenisMotion() {
        pauseHeroCarouselIfReducedMotion();

        if (!window.gsap || typeof window.gsap.registerPlugin !== 'function' || typeof window.ScrollTrigger !== 'function') {
            initScrollRevealFallback();
            return;
        }

        var gsap = window.gsap;
        var ScrollTrigger = window.ScrollTrigger;
        gsap.registerPlugin(ScrollTrigger);
        document.documentElement.classList.add('gsap-motion-active');

        var mm = gsap.matchMedia();

        mm.add('(prefers-reduced-motion: no-preference)', function () {
            var progressBar = document.getElementById('smScrollProgress');
            if (progressBar) {
                gsap.to(progressBar, {
                    scaleX: 1,
                    ease: 'none',
                    scrollTrigger: {
                        trigger: document.documentElement,
                        start: 'top top',
                        end: 'bottom bottom',
                        scrub: 0.15
                    }
                });
            }

            // Preserve Slide 1 immediate LCP paint; only animate subsequent carousel transitions
            var carousel = document.getElementById('simmenHeroCarousel');
            if (carousel) {
                carousel.addEventListener('slid.bs.carousel', function (event) {
                    animateHeroSlide(event.relatedTarget || carousel.querySelector('.carousel-item.active'));
                });
            }

            var batchTargets = gsap.utils.toArray('.sm-cat-bento, .simmen-card');
            if (batchTargets.length) {
                gsap.set(batchTargets, { y: 18, autoAlpha: 0 });
                ScrollTrigger.batch(batchTargets, {
                    start: 'top 92%',
                    once: true,
                    onEnter: function (batch) {
                        gsap.to(batch, {
                            y: 0,
                            autoAlpha: 1,
                            duration: 0.55,
                            stagger: 0.055,
                            ease: 'power2.out',
                            overwrite: true,
                            clearProps: 'transform,opacity,visibility'
                        });
                    }
                });

                ScrollTrigger.refresh();

                // Safety net: ensure cards already inside viewport never remain hidden
                setTimeout(function () {
                    batchTargets.forEach(function (el) {
                        var rect = el.getBoundingClientRect();
                        if (rect.top < window.innerHeight * 1.05 && getComputedStyle(el).opacity === '0') {
                            gsap.set(el, { y: 0, autoAlpha: 1, clearProps: 'transform,opacity,visibility' });
                        }
                    });
                }, 900);
            }

            var parallaxImg = document.querySelector('#smAtelierSection [data-gsap-parallax]');
            if (parallaxImg) {
                gsap.fromTo(
                    parallaxImg,
                    { yPercent: -5, scale: 1.06 },
                    {
                        yPercent: 5,
                        scale: 1.06,
                        ease: 'none',
                        scrollTrigger: {
                            trigger: '#smAtelierSection',
                            start: 'top bottom',
                            end: 'bottom top',
                            scrub: 0.4
                        }
                    }
                );
            }
        });

        mm.add('(prefers-reduced-motion: no-preference) and (pointer: fine)', function () {
            var isTouchNarrow = window.innerWidth < 1024 && 'ontouchstart' in window;
            if (isTouchNarrow || typeof window.Lenis !== 'function') {
                return;
            }

            var lenis = new window.Lenis({
                duration: 1.05,
                easing: function (t) { return Math.min(1, 1.001 - Math.pow(2, -10 * t)); },
                smoothWheel: true,
                syncTouch: false
            });

            window.__simmenLenis = lenis;
            document.documentElement.classList.add('lenis-active');

            lenis.on('scroll', ScrollTrigger.update);
            var tickerFn = function (time) {
                lenis.raf(time * 1000);
            };
            gsap.ticker.add(tickerFn);
            gsap.ticker.lagSmoothing(0);

            function handleOverlayOpen() {
                lenis.stop();
            }

            function handleOverlayClose() {
                if (document.querySelectorAll('.modal.show, .offcanvas.show').length === 0) {
                    lenis.start();
                }
            }

            document.addEventListener('show.bs.offcanvas', handleOverlayOpen);
            document.addEventListener('show.bs.modal', handleOverlayOpen);
            document.addEventListener('hidden.bs.offcanvas', handleOverlayClose);
            document.addEventListener('hidden.bs.modal', handleOverlayClose);

            return function () {
                document.removeEventListener('show.bs.offcanvas', handleOverlayOpen);
                document.removeEventListener('show.bs.modal', handleOverlayOpen);
                document.removeEventListener('hidden.bs.offcanvas', handleOverlayClose);
                document.removeEventListener('hidden.bs.modal', handleOverlayClose);
                gsap.ticker.remove(tickerFn);
                lenis.destroy();
                window.__simmenLenis = null;
                document.documentElement.classList.remove('lenis-active');
            };
        });

        mm.add('(prefers-reduced-motion: reduce)', function () {
            gsap.set('.sm-cat-bento, .simmen-card, .reveal-up', {
                clearProps: 'transform,opacity,visibility'
            });
        });

        window.addEventListener('load', function () {
            ScrollTrigger.refresh();
        });
    }

    function initCountUp() {
        var counters = document.querySelectorAll('[data-countup]');
        if (!counters.length) return;
        var reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

        counters.forEach(function (el) {
            var target = Number(el.dataset.target || 0);
            if (!Number.isFinite(target) || target <= 0 || reduced) {
                el.textContent = target.toLocaleString('de-DE');
                return;
            }
            var duration = 650;
            var start = performance.now();
            function tick(now) {
                var progress = Math.min((now - start) / duration, 1);
                var eased = 1 - Math.pow(1 - progress, 3);
                var current = Math.round(target * eased);
                el.textContent = current.toLocaleString('de-DE');
                if (progress < 1) {
                    requestAnimationFrame(tick);
                } else {
                    el.textContent = target.toLocaleString('de-DE');
                }
            }
            requestAnimationFrame(tick);
        });
    }

    function initQtyStepper() {
        document.querySelectorAll('[data-qty-stepper]').forEach(function (wrap) {
            var input = wrap.querySelector('input[type="number"]');
            var decBtn = wrap.querySelector('[data-qty-dec]');
            var incBtn = wrap.querySelector('[data-qty-inc]');
            if (!input) return;

            if (decBtn) {
                decBtn.addEventListener('click', function () {
                    var min = Number(input.min || 1);
                    var val = Number(input.value || 1);
                    input.value = String(Math.max(min, val - 1));
                });
            }
            if (incBtn) {
                incBtn.addEventListener('click', function () {
                    var max = Number(input.max || 999);
                    var val = Number(input.value || 1);
                    input.value = String(Math.min(max, val + 1));
                });
            }
        });
    }

    function initProductZoomAndStickyBar() {
        var stage = document.querySelector('[data-zoom-stage]');
        if (stage) {
            var img = stage.querySelector('img');
            if (img) {
                stage.addEventListener('mousemove', function (e) {
                    var rect = stage.getBoundingClientRect();
                    var x = ((e.clientX - rect.left) / rect.width) * 100;
                    var y = ((e.clientY - rect.top) / rect.height) * 100;
                    img.style.transformOrigin = x.toFixed(1) + '% ' + y.toFixed(1) + '%';
                    img.style.transform = 'scale(1.45)';
                });
                stage.addEventListener('mouseleave', function () {
                    img.style.transformOrigin = 'center center';
                    img.style.transform = '';
                });
            }
        }

        var stickyBar = document.getElementById('smStickyBuyBar');
        var primaryActions = document.getElementById('smPrimaryBuyActions');
        if (stickyBar && primaryActions) {
            function syncSticky() {
                var rect = primaryActions.getBoundingClientRect();
                stickyBar.classList.toggle('is-visible', rect.bottom < 0);
            }
            window.addEventListener('scroll', syncSticky, { passive: true });
            syncSticky();
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        initNavbarScroll();
        initGsapAndLenisMotion();
        initCountUp();
        initQtyStepper();
        initProductZoomAndStickyBar();
    });
})();
