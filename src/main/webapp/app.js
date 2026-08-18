const commentForm = document.getElementById("comment-form");
const authorInput = document.getElementById("author");
const textInput = document.getElementById("text");
const commentsList = document.getElementById("comments-list");
const statusMessage = document.getElementById("status-message");

async function fetchComments() {
    let response;
    try {
        response = await fetch("/comments");
    } catch (requestError) {
        statusMessage.textContent = "Не вдалося завантажити відгуки.";
        return;
    }

    if (!response.ok) {
        statusMessage.textContent = "Не вдалося завантажити відгуки.";
        return;
    }

    const comments = await response.json();
    renderComments(comments);
}

function renderComments(comments) {
    commentsList.textContent = "";

    if (comments.length === 0) {
        const emptyItem = document.createElement("li");
        emptyItem.textContent = "Відгуків поки немає.";
        commentsList.appendChild(emptyItem);
        return;
    }

    for (const comment of comments) {
        const commentItem = document.createElement("li");

        const authorElement = document.createElement("strong");
        authorElement.textContent = comment.author;
        commentItem.appendChild(authorElement);

        const textElement = document.createElement("p");
        textElement.textContent = comment.text;
        commentItem.appendChild(textElement);

        if (comment.createdAt) {
            const dateElement = document.createElement("small");
            dateElement.textContent = comment.createdAt;
            commentItem.appendChild(dateElement);
        }

        commentsList.appendChild(commentItem);
    }
}

async function submitComment(event) {
    event.preventDefault();

    const formData = new URLSearchParams();
    formData.set("author", authorInput.value);
    formData.set("text", textInput.value);

    let response;
    try {
        response = await fetch("/comments", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"
            },
            body: formData.toString()
        });
    } catch (requestError) {
        statusMessage.textContent = "Не вдалося зберегти відгук.";
        return;
    }

    if (response.status === 204) {
        commentForm.reset();
        statusMessage.textContent = "";
        await fetchComments();
        return;
    }

    if (response.status === 400) {
        statusMessage.textContent = "Перевірте автора та текст відгуку.";
        return;
    }

    statusMessage.textContent = "Не вдалося зберегти відгук.";
}

commentForm.addEventListener("submit", submitComment);
fetchComments();
