/* Ajax busy controls; Wicket listener lifecycle follows Wicket Oat (MIT, see NOTICE). */
(function () {
    'use strict';
    var api = window.Shadwick = window.Shadwick || {};
    if (api.busy) return;
    var active = new Map();
    // How long a control waits for the page a response redirects to. The browser doesn't say when it stays, for
    // instance because the address was a download, so the control then works again after this time.
    var LEAVING_MILLIS = 10000;
    function restore(element, name, value) {
        if (value === null) element.removeAttribute(name); else element.setAttribute(name, value);
    }
    function finish(state) {
        if (!state || active.get(state.element) !== state) return;
        active.delete(state.element);
        clearTimeout(state.leaving);
        if (state.quiet) return;
        restore(state.element, 'aria-busy', state.busy);
        restore(state.element, 'aria-disabled', state.disabled);
        restore(state.element, 'data-sw-busy', state.mark);
        state.indicator.remove();
    }
    function redirects(xhr) {
        return !!xhr && (!!(xhr.getResponseHeader && xhr.getResponseHeader('Ajax-Location'))
            || !!(xhr.responseXML && xhr.responseXML.getElementsByTagName('redirect').length));
    }
    function mark(attrs, state) {
        active.set(state.element, state); attrs.swBusyState = state;
        // A request that isn't sent at once may never be, without a word from Wicket: an "active" channel ignores it,
        // a "drop" channel and throttling may replace it. Let go of the control, and take it again in before.
        setTimeout(function () {
            if (!state.started && (attrs.tr || /\|[ad]$/.test(attrs.ch))) finish(state);
        }, 0);
    }
    api.busy = {
        // quiet: only ignores repeated activation, and shows nothing
        start: function (attrs, quiet) {
            attrs.swBusyRejected = false; attrs.swBusyState = null;
            var element = document.getElementById(attrs.c);
            if (!element) return;
            if (quiet) {
                if (active.has(element)) attrs.swBusyRejected = true;
                else mark(attrs, {element: element, quiet: true});
                return;
            }
            if (active.has(element) || element.disabled || element.getAttribute('aria-disabled') === 'true'
                    || element.getAttribute('aria-busy') === 'true') {
                attrs.swBusyRejected = true;
                return;
            }
            var indicator = document.createElement('span');
            indicator.className = 'sw-busy-indicator';
            var spinner = document.createElement('span');
            spinner.className = 'sw-busy-spinner'; spinner.setAttribute('aria-hidden', 'true');
            var text = document.createElement('span');
            text.className = 'sw-busy-label'; text.textContent = element.dataset.swBusyLabel || 'Loading';
            indicator.append(spinner, text);
            var state = {element: element, indicator: indicator, busy: element.getAttribute('aria-busy'),
                disabled: element.getAttribute('aria-disabled'), mark: element.getAttribute('data-sw-busy')};
            mark(attrs, state);
            element.setAttribute('aria-busy', 'true'); element.setAttribute('aria-disabled', 'true');
            element.setAttribute('data-sw-busy', 'true');
            // Keep native submit controls enabled so Wicket can serialize the submitter and its form.
            if (element.tagName === 'INPUT') {
                indicator.classList.add('sw-busy-input-indicator'); indicator.setAttribute('role', 'status'); element.after(indicator);
            } else element.prepend(indicator);
        },
        before: function (attrs) {
            var state = attrs.swBusyState;
            if (state && active.get(state.element) !== state) api.busy.start(attrs, state.quiet);
            if (attrs.swBusyState) attrs.swBusyState.started = true;
        },
        // Before done: the browser shows the old page until the next one has arrived, and a click there must not count
        complete: function (attrs, xhr) {
            var state = attrs.swBusyState;
            if (state && redirects(xhr)) state.leaving = setTimeout(function () { finish(state); }, LEAVING_MILLIS);
        },
        done: function (attrs) {
            var state = attrs.swBusyState;
            if (state && !state.leaving) finish(state);
        }
    };
    window.addEventListener('pageshow', function (event) { if (event.persisted) active.forEach(finish); });
})();
