// Client-side validation: both passwords must be equal.
// The form is only submitted if the validation succeeds.
// Note: This check runs in the browser and can be bypassed!

const form = document.getElementById("password-form");
const password = document.getElementById("password");
const confirm = document.getElementById("confirm");
const hint = document.getElementById("confirm-hint");

function passwordsMatch()
{
    if (confirm.value !== password.value)
    {
        // Marks the field as invalid (CSS :user-invalid) and
        // stores the message shown by the browser
        confirm.setCustomValidity("The passwords do not match.");
        hint.textContent = "The passwords do not match.";
        hint.classList.add("error");
        return false;
    }
    confirm.setCustomValidity("");
    hint.textContent = "Enter the same password again.";
    hint.classList.remove("error");
    return true;
}

// Immediate feedback while typing
password.addEventListener("input", passwordsMatch);
confirm.addEventListener("input", passwordsMatch);

// Validate again before the form is submitted
form.addEventListener("submit", (event) =>
{
    if (!passwordsMatch())
    {
        event.preventDefault();     // do not send the request
        confirm.reportValidity();   // show the message
    }
});
