
const API_URL = "http://localhost:8080/api";

let allTasks = [];
let editingId = null;
let currentRole = localStorage.getItem("taskflow_role") || "EMPLOYEE";
let employees = [];
let token = localStorage.getItem("taskflow_token");

const form = document.getElementById("taskForm");
const taskContainer = document.getElementById("tasks");

async function apiRequest(url, options = {}) {
    const headers = { ...(options.headers || {}) };

    if (token) headers.Authorization = `Bearer ${token}`;

    const response = await fetch(url, { ...options, headers });

    if (response.status === 401) {
        logout();
        throw new Error("Session expired. Please login again.");
    }

    return response;
}

function displayUserInfo(name, role) {
    document.getElementById("userName").textContent = name || "User";
    document.getElementById("userRole").textContent = role || "EMPLOYEE";
}

function showLogin() {
    document.getElementById("authSection").classList.remove("hidden");
    document.getElementById("appSection").classList.add("hidden");
    document.getElementById("loginSection").classList.remove("hidden");
    document.getElementById("registerSection").classList.add("hidden");
}

function showRegister() {
    document.getElementById("loginSection").classList.add("hidden");
    document.getElementById("registerSection").classList.remove("hidden");
}

document.getElementById("showRegister").addEventListener("click", event => {
    event.preventDefault();
    showRegister();
});

document.getElementById("showLogin").addEventListener("click", event => {
    event.preventDefault();
    showLogin();
});

// LOGIN
document.getElementById("loginForm").addEventListener("submit", async event => {
    event.preventDefault();

    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;
    const message = document.getElementById("loginMessage");

    message.textContent = "Logging in...";

    try {
        const response = await fetch(`${API_URL}/auth/login`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ email, password })
        });

        const data = await response.json();

        if (!response.ok) throw new Error(data.message || "Login failed.");
        if (!data.token) throw new Error("Login token missing.");

        token = data.token;
        currentRole = data.role || "EMPLOYEE";

        localStorage.setItem("taskflow_token", token);
        localStorage.setItem("taskflow_role", currentRole);
        localStorage.setItem("taskflow_name", data.name || email);

        displayUserInfo(data.name || email, currentRole);

        document.getElementById("authSection").classList.add("hidden");
        document.getElementById("appSection").classList.remove("hidden");

        await loadEmployees();
        await loadTasks();

    } catch (error) {
        message.textContent = error.message;
    }
});

// REGISTRATION
document.getElementById("registerForm").addEventListener("submit", async event => {
    event.preventDefault();

    const name = document.getElementById("registerName").value.trim();
    const email = document.getElementById("registerEmail").value.trim();
    const password = document.getElementById("registerPassword").value;
    const message = document.getElementById("registerMessage");

    message.textContent = "Creating account...";

    try {
        const response = await fetch(`${API_URL}/auth/register`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ name, email, password })
        });

        const data = await response.text();

        if (!response.ok) throw new Error(data || "Registration failed.");

        message.textContent = "Registration successful! Please login.";
        message.style.color = "green";
        document.getElementById("registerForm").reset();

    } catch (error) {
        message.textContent = error.message;
        message.style.color = "red";
    }
});

// LOGOUT
function logout() {
    token = null;
    currentRole = "EMPLOYEE";
    employees = [];
    allTasks = [];

    localStorage.removeItem("taskflow_token");
    localStorage.removeItem("taskflow_role");
    localStorage.removeItem("taskflow_name");

    showLogin();
}

document.getElementById("logoutBtn").addEventListener("click", logout);

// INITIAL SETUP
document.addEventListener("DOMContentLoaded", async () => {
    if (!token) {
        showLogin();
        return;
    }

    currentRole = localStorage.getItem("taskflow_role") || "EMPLOYEE";

    displayUserInfo(localStorage.getItem("taskflow_name"), currentRole);

    document.getElementById("authSection").classList.add("hidden");
    document.getElementById("appSection").classList.remove("hidden");

    await loadEmployees();
    await loadTasks();
});

// LOAD EMPLOYEES
async function loadEmployees() {
    const group = document.getElementById("assignEmployeeGroup");
    const select = document.getElementById("assignedTo");
    const panel = document.getElementById("approvalPanel");

    if (currentRole !== "ADMIN") {
        group.classList.add("hidden");
        panel.classList.add("hidden");
        return;
    }

    group.classList.remove("hidden");
    panel.classList.remove("hidden");

    try {
        const response = await apiRequest(`${API_URL}/users/employees`);

        if (!response.ok) throw new Error("Could not load employees.");

        employees = await response.json();

        select.innerHTML = '<option value="">Select Employee</option>';

        employees.forEach(employee => {
            const option = document.createElement("option");
            option.value = employee.id;
            option.textContent = `${employee.name} (${employee.email})`;
            select.appendChild(option);
        });

    } catch (error) {
        console.error(error);
        alert("Unable to load employees: " + error.message);
    }
}

// CREATE OR UPDATE TASK
form.addEventListener("submit", async event => {
    event.preventDefault();

    const existingTask = allTasks.find(task => task.id === editingId);
    const selectedEmployee = document.getElementById("assignedTo").value;

    const task = {
        title: document.getElementById("title").value.trim(),
        description: document.getElementById("description").value.trim(),
        priority: document.getElementById("priority").value,
        status: document.getElementById("status").value,
        dueDate: document.getElementById("dueDate").value || null,
        projectId: existingTask?.projectId ?? null,
        assignedTo: currentRole === "ADMIN"
            ? (selectedEmployee ? Number(selectedEmployee) : null)
            : (existingTask?.assignedTo ?? null)
    };

    if (!task.title) {
        alert("Please enter a task title.");
        return;
    }

    if (currentRole === "ADMIN" && !selectedEmployee) {
        alert("Please select an employee.");
        return;
    }

    try {
        const isEditing = editingId !== null;

        const response = await apiRequest(
            isEditing ? `${API_URL}/tasks/${editingId}` : `${API_URL}/tasks`,
            {
                method: isEditing ? "PUT" : "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(task)
            }
        );

        if (!response.ok) throw new Error(`Request failed: ${response.status}`);

        alert(isEditing
            ? "Task updated successfully!"
            : currentRole === "EMPLOYEE"
                ? "Task submitted for admin approval!"
                : "Task created successfully!");

        resetForm();
        await loadTasks();

    } catch (error) {
        alert("Could not save task: " + error.message);
    }
});

// LOAD TASKS
async function loadTasks() {
    try {
        const response = await apiRequest(`${API_URL}/tasks`);

        if (!response.ok) throw new Error("Could not load tasks.");

        allTasks = await response.json();

        updateStatistics();
        displayTasks();

        if (currentRole === "ADMIN") {
            await loadApprovalTasks();
        }

    } catch (error) {
        console.error(error);
        if (token) taskContainer.textContent = "Unable to load tasks: " + error.message;
    }
}

// STATISTICS
function updateStatistics() {
    document.getElementById("totalTasks").textContent = allTasks.length;
    document.getElementById("pendingTasks").textContent =
        allTasks.filter(task => task.status === "PENDING").length;
    document.getElementById("progressTasks").textContent =
        allTasks.filter(task => task.status === "IN_PROGRESS").length;
    document.getElementById("completedTasks").textContent =
        allTasks.filter(task => task.status === "COMPLETED").length;
}

// DISPLAY TASKS
function displayTasks() {
    taskContainer.innerHTML = "";

    const search = document.getElementById("searchInput").value.toLowerCase();
    const status = document.getElementById("statusFilter").value;
    const priority = document.getElementById("priorityFilter").value;

    const filteredTasks = allTasks.filter(task => {
        const matchesSearch =
            (task.title || "").toLowerCase().includes(search) ||
            (task.description || "").toLowerCase().includes(search);

        return matchesSearch &&
            (!status || task.status === status) &&
            (!priority || task.priority === priority);
    });

    if (filteredTasks.length === 0) {
        const empty = document.createElement("p");
        empty.className = "empty";
        empty.textContent = "No tasks found.";
        taskContainer.appendChild(empty);
        return;
    }

    filteredTasks.forEach(task => {
        const card = document.createElement("div");
        card.className = "task-card";

        const title = document.createElement("h3");
        title.textContent = task.title;

        const description = document.createElement("p");
        description.textContent = task.description || "No description";

        const priorityText = document.createElement("p");
        priorityText.textContent = "Priority: " + task.priority;

        const dueDate = document.createElement("p");
        dueDate.textContent = "Due date: " + (task.dueDate || "Not specified");

        const approvalText = document.createElement("p");
        approvalText.textContent =
            "Approval: " + (task.approvalStatus || "APPROVED");

        const statusSelect = document.createElement("select");
        statusSelect.className = "status-select";

        [
            ["PENDING", "Pending"],
            ["IN_PROGRESS", "In Progress"],
            ["COMPLETED", "Completed"]
        ].forEach(([value, label]) => {
            const option = document.createElement("option");
            option.value = value;
            option.textContent = label;
            statusSelect.appendChild(option);
        });

        statusSelect.value = task.status;
        statusSelect.addEventListener("change", () =>
            changeStatus(task.id, statusSelect.value)
        );

        const actions = document.createElement("div");
        actions.className = "task-actions";

        const editButton = document.createElement("button");
        editButton.textContent = "Edit";
        editButton.className = "edit-btn";
        editButton.addEventListener("click", () => editTask(task));

        const deleteButton = document.createElement("button");
        deleteButton.textContent = "Delete";
        deleteButton.className = "delete-btn";
        deleteButton.addEventListener("click", () => deleteTask(task.id));

        actions.appendChild(editButton);
        actions.appendChild(deleteButton);

        card.append(title, description, priorityText, dueDate,
            approvalText, statusSelect, actions);

        taskContainer.appendChild(card);
    });
}

// ADMIN APPROVAL PANEL
async function loadApprovalTasks() {
    if (currentRole !== "ADMIN") return;

    const panel = document.getElementById("approvalPanel");
    const container = document.getElementById("approvalTasks");

    panel.classList.remove("hidden");
    container.innerHTML = "";

    try {
        const response = await apiRequest(`${API_URL}/tasks/pending-approval`);

        if (!response.ok) throw new Error("Could not load approval requests.");

        const pendingTasks = await response.json();

        const heading = document.createElement("h3");
        heading.textContent = "Tasks waiting for approval";
        container.appendChild(heading);

        if (pendingTasks.length === 0) {
            const empty = document.createElement("p");
            empty.textContent = "No pending approval requests.";
            container.appendChild(empty);
        }

        pendingTasks.forEach(task => {
            const card = document.createElement("div");
            card.className = "task-card";

            const title = document.createElement("h3");
            title.textContent = task.title;

            const description = document.createElement("p");
            description.textContent = task.description || "No description";

            const priority = document.createElement("p");
            priority.textContent = "Priority: " + task.priority;

            const approveButton = document.createElement("button");
            approveButton.textContent = "Approve";
            approveButton.addEventListener("click", () => approveTask(task.id));

            const rejectButton = document.createElement("button");
            rejectButton.textContent = "Reject";
            rejectButton.className = "delete-btn";
            rejectButton.addEventListener("click", () => rejectTask(task.id));

            card.append(title, description, priority, approveButton, rejectButton);
            container.appendChild(card);
        });

        const unassignedTasks = allTasks.filter(task =>
            task.approvalStatus === "APPROVED" &&
            task.assignedTo == null
        );

        const assignmentHeading = document.createElement("h3");
        assignmentHeading.textContent = "Approved tasks awaiting assignment";
        container.appendChild(assignmentHeading);

        if (unassignedTasks.length === 0) {
            const empty = document.createElement("p");
            empty.textContent = "No approved tasks waiting for assignment.";
            container.appendChild(empty);
        }

        unassignedTasks.forEach(task => createAssignmentCard(task, container));

    } catch (error) {
        console.error(error);
        container.textContent = "Unable to load approval requests: " + error.message;
    }
}

// EMPLOYEE ASSIGNMENT CARD - ALIGNED CHECKBOXES
function createAssignmentCard(task, container) {
    const card = document.createElement("div");
    card.className = "task-card";

    const title = document.createElement("h3");
    title.textContent = task.title;

    const description = document.createElement("p");
    description.textContent = task.description || "No description";

    const employeeHeading = document.createElement("p");
    employeeHeading.textContent = "Select employees to assign:";

    const employeeList = document.createElement("div");

    employees.forEach(employee => {
        const label = document.createElement("label");

        label.style.display = "flex";
        label.style.alignItems = "center";
        label.style.gap = "10px";
        label.style.margin = "10px 0";

        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.value = employee.id;
        checkbox.className = "employee-assignment-checkbox";

        checkbox.style.width = "18px";
        checkbox.style.height = "18px";
        checkbox.style.margin = "0";
        checkbox.style.flexShrink = "0";

        label.appendChild(checkbox);
        label.appendChild(
            document.createTextNode(`${employee.name} (${employee.email})`)
        );

        employeeList.appendChild(label);
    });

    const allLabel = document.createElement("label");

    allLabel.style.display = "flex";
    allLabel.style.alignItems = "center";
    allLabel.style.gap = "10px";
    allLabel.style.margin = "10px 0";

    const allCheckbox = document.createElement("input");
    allCheckbox.type = "checkbox";

    allCheckbox.style.width = "18px";
    allCheckbox.style.height = "18px";
    allCheckbox.style.margin = "0";
    allCheckbox.style.flexShrink = "0";

    allLabel.appendChild(allCheckbox);
    allLabel.appendChild(document.createTextNode("Assign to all employees"));

    allCheckbox.addEventListener("change", () => {
        employeeList.querySelectorAll("input").forEach(checkbox => {
            checkbox.checked = allCheckbox.checked;
        });
    });

    const assignButton = document.createElement("button");
    assignButton.textContent = "Assign Selected Employees";

    assignButton.addEventListener("click", () => {
        const selectedIds = Array.from(
            employeeList.querySelectorAll("input:checked")
        ).map(checkbox => Number(checkbox.value));

        assignTask(task.id, selectedIds);
    });

    card.append(
        title,
        description,
        employeeHeading,
        employeeList,
        allLabel,
        assignButton
    );

    container.appendChild(card);
}

// APPROVE TASK
async function approveTask(taskId) {
    if (!confirm("Approve this task?")) return;

    try {
        const response = await apiRequest(
            `${API_URL}/tasks/${taskId}/approval?decision=APPROVED`,
            { method: "PUT" }
        );

        if (!response.ok) throw new Error("Task approval failed.");

        alert("Task approved! You can now assign employees.");
        await loadTasks();

    } catch (error) {
        alert("Could not approve task: " + error.message);
    }
}

// REJECT TASK
async function rejectTask(taskId) {
    if (!confirm("Are you sure you want to reject this task?")) return;

    try {
        const response = await apiRequest(
            `${API_URL}/tasks/${taskId}/approval?decision=REJECTED`,
            { method: "PUT" }
        );

        if (!response.ok) throw new Error("Task rejection failed.");

        alert("Task rejected.");
        await loadTasks();

    } catch (error) {
        alert("Could not reject task: " + error.message);
    }
}

// ASSIGN TASK
async function assignTask(taskId, employeeIds) {
    if (employeeIds.length === 0) {
        alert("Please select at least one employee.");
        return;
    }

    try {
        const response = await apiRequest(
            `${API_URL}/tasks/${taskId}/assign`,
            {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(employeeIds)
            }
        );

        if (!response.ok) throw new Error("Task assignment failed.");

        alert("Task successfully assigned to selected employees!");
        await loadTasks();

    } catch (error) {
        alert("Could not assign task: " + error.message);
    }
}

// EDIT TASK
function editTask(task) {
    editingId = task.id;

    document.getElementById("title").value = task.title || "";
    document.getElementById("description").value = task.description || "";
    document.getElementById("priority").value = task.priority || "MEDIUM";
    document.getElementById("status").value = task.status || "PENDING";
    document.getElementById("dueDate").value = task.dueDate || "";

    if (currentRole === "ADMIN") {
        document.getElementById("assignedTo").value =
            task.assignedTo == null ? "" : String(task.assignedTo);
    }

    document.getElementById("formHeading").textContent = "Edit Task";
    document.getElementById("saveBtn").textContent = "Update Task";
    document.getElementById("cancelBtn").classList.remove("hidden");

    window.scrollTo({ top: 0, behavior: "smooth" });
}

// DELETE TASK
async function deleteTask(id) {
    if (!confirm("Are you sure you want to delete this task?")) return;

    try {
        const response = await apiRequest(`${API_URL}/tasks/${id}`, {
            method: "DELETE"
        });

        if (!response.ok) throw new Error("Delete failed.");

        alert("Task deleted successfully!");
        await loadTasks();

    } catch (error) {
        alert("Could not delete task: " + error.message);
    }
}

// CHANGE TASK STATUS
async function changeStatus(id, newStatus) {
    const task = allTasks.find(item => item.id === id);
    if (!task) return;

    const updatedTask = {
        title: task.title,
        description: task.description,
        priority: task.priority,
        status: newStatus,
        dueDate: task.dueDate || null,
        projectId: task.projectId ?? null,
        assignedTo: task.assignedTo ?? null
    };

    try {
        const response = await apiRequest(`${API_URL}/tasks/${id}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(updatedTask)
        });

        if (!response.ok) throw new Error("Status update failed.");

        await loadTasks();

    } catch (error) {
        alert("Could not update status: " + error.message);
        await loadTasks();
    }
}

// RESET FORM
document.getElementById("cancelBtn").addEventListener("click", resetForm);

function resetForm() {
    form.reset();
    editingId = null;

    document.getElementById("formHeading").textContent = "Create New Task";
    document.getElementById("saveBtn").textContent = "Submit Task";
    document.getElementById("cancelBtn").classList.add("hidden");
}

// SEARCH AND FILTERS
document.getElementById("searchInput").addEventListener("input", displayTasks);
document.getElementById("statusFilter").addEventListener("change", displayTasks);
document.getElementById("priorityFilter").addEventListener("change", displayTasks);
