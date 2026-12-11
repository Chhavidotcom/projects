const form = document.getElementById("shorten-form");
const result = document.getElementById("result");

form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const longUrl = document.getElementById("long-url").value.trim();
    result.className = "";
    result.textContent = "Creating short link...";

    try {
        const response = await fetch("/shorten", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ url: longUrl })
        });

        const data = await response.json().catch(() => ({}));

        if (!response.ok) {
            throw new Error(
                data.detail || data.message || `Request failed (${response.status})`
            );
        }

        const link = document.createElement("a");
        link.href = data.shortUrl;
        link.textContent = data.shortUrl;
        link.target = "_blank";
        link.rel = "noopener noreferrer";

        const copyButton = document.createElement("button");
        copyButton.type = "button";
        copyButton.className = "copy-btn";
        copyButton.textContent = "Copy";
        copyButton.addEventListener("click", async () => {
            await navigator.clipboard.writeText(data.shortUrl);
            copyButton.textContent = "Copied!";
        });

        const box = document.createElement("div");
        box.className = "result-box";
        box.append(link, copyButton);
        result.replaceChildren(box);
    } catch (error) {
        result.className = "error";
        result.textContent = error.message;
    }
});
