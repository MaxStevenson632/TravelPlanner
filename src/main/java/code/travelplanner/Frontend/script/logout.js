import {API_BASE_URL} from "./configuration.js";
import {token} from "./auth.js";

export async function logout() {

    try {

        // Wait for response, a raw data stream
        const response = await fetch(`${API_BASE_URL}/travelplanner/logout`, {
            method: "POST",
            headers: {
                "Authorization" : `Bearer ${token}`,
                "Content-Type" : "application/json"
            },
        })

        if (response.ok) {
            // Parse raw data into JSON object
            const data = await response.json();
            console.log("Logout successful");
            // Redirect to /index page after successful login
            window.location.href = "../index/login.html";

        } else {
            const errorData = await response.json();
            console.log(errorData);
            alert(errorData.message || errorData.error || "An unexpected error occurred");
        }

    } catch (error) {
        console.log("Error logging out of account", error);
    }
}