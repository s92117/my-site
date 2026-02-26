(function () {

    const chatWindow = document.getElementById("chatWindow");
    const inputField = document.getElementById("userMessage");

    if (!chatWindow || !inputField) return;

    // Send button click support
    window.sendMessage = function () {
        const message = inputField.value.trim();

        if (!message) return;

        addMessage(message, "user");
        inputField.value = "";
        inputField.focus();

        showTypingIndicator();

        fetch("/libs/granite/csrf/token.json")
            .then(res => res.json())
            .then(token => {
                return fetch("/bin/mysite/chatbot", {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json",
                        "CSRF-Token": token.token
                    },
                    body: JSON.stringify({ message: message })
                });
            })
            .then(response => {
                if (!response.ok) {
                    throw new Error("Server error");
                }
                return response.json();
            })
            .then(data => {
                removeTypingIndicator();
                addMessage(data.reply || "No response received.", "bot");
            })
            .catch(error => {
                removeTypingIndicator();
                addMessage("⚠️ Error contacting AI service.", "bot");
                console.error("Chatbot Error:", error);
            });
    };

    // Add message to UI
    function addMessage(text, sender) {
        const messageDiv = document.createElement("div");
        messageDiv.classList.add("message", sender);
        messageDiv.innerHTML = text; // allows HTML links from backend
        chatWindow.appendChild(messageDiv);
        scrollToBottom();
    }

    // Typing indicator
    function showTypingIndicator() {
        const typingDiv = document.createElement("div");
        typingDiv.classList.add("message", "bot");
        typingDiv.id = "typingIndicator";
        typingDiv.innerHTML = "Typing...";
        chatWindow.appendChild(typingDiv);
        scrollToBottom();
    }

    function removeTypingIndicator() {
        const typingDiv = document.getElementById("typingIndicator");
        if (typingDiv) typingDiv.remove();
    }

    // Auto scroll
    function scrollToBottom() {
        chatWindow.scrollTop = chatWindow.scrollHeight;
    }

    // Enter key support
    inputField.addEventListener("keypress", function (e) {
        if (e.key === "Enter") {
            e.preventDefault();
            sendMessage();
        }
    });

})();