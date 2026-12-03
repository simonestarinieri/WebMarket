/* =====================================================================
   WebMarket - client-side behaviour
   The pages work without JavaScript; these helpers only improve the
   experience. Every lookup is guarded so that a missing element can
   never break the whole script.
   ===================================================================== */
(function () {
    "use strict";

    /**
     * Shows only the attribute group of the selected category and hides the
     * "indifferent" text inputs for the features flagged as indifferent.
     */
    function initRequestForm() {
        var form = document.getElementById("newRequestForm");
        if (!form) {
            return;
        }
        var select = form.querySelector("#category");
        if (!select) {
            return;
        }
        var groups = form.querySelectorAll(".attribute-group");

        function syncGroups() {
            var selected = select.value;
            Array.prototype.forEach.call(groups, function (group) {
                var match = group.getAttribute("data-category") === selected;
                group.hidden = !match;
                group.setAttribute("aria-hidden", match ? "false" : "true");
            });
        }

        function syncIndifferent(checkbox) {
            var targetId = checkbox.getAttribute("data-indifferent-for");
            if (!targetId) {
                return;
            }
            var input = document.getElementById(targetId);
            if (!input) {
                return;
            }
            input.disabled = checkbox.checked;
            if (checkbox.checked) {
                input.value = "";
                input.setAttribute("placeholder", "Indifferent");
            } else {
                input.removeAttribute("placeholder");
            }
        }

        select.addEventListener("change", syncGroups);
        Array.prototype.forEach.call(
            form.querySelectorAll("input[data-indifferent-for]"),
            function (checkbox) {
                checkbox.addEventListener("change", function () {
                    syncIndifferent(checkbox);
                });
                syncIndifferent(checkbox);
            }
        );
        syncGroups();
    }

    /**
     * Closes the flash banners (success / error returned by a form) after a
     * few seconds. Only banners marked with data-autodismiss are touched, so
     * permanent notices (e.g. a rejection motivation) never disappear.
     */
    function initBanners() {
        var banners = document.querySelectorAll(".alert[data-autodismiss]");
        Array.prototype.forEach.call(banners, function (banner) {
            window.setTimeout(function () {
                banner.style.transition = "opacity .4s ease";
                banner.style.opacity = "0";
                window.setTimeout(function () {
                    if (banner.parentNode) {
                        banner.parentNode.removeChild(banner);
                    }
                }, 450);
            }, 6000);
        });
    }

    /**
     * Asks for confirmation before an action that cannot be undone.
     */
    function initConfirmations() {
        var buttons = document.querySelectorAll("[data-confirm]");
        Array.prototype.forEach.call(buttons, function (button) {
            button.addEventListener("click", function (event) {
                if (!window.confirm(button.getAttribute("data-confirm"))) {
                    event.preventDefault();
                }
            });
        });
    }

    document.addEventListener("DOMContentLoaded", function () {
        initRequestForm();
        initBanners();
        initConfirmations();
    });
}());
