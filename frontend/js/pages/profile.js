
/* ====================================================================
   SkillSync — Student Profile & Settings Page Module
   ==================================================================== */

const ProfilePage = {
    async render(params = {}) {
        const currentUser = Auth.getCurrentUser();
        const profileId = params.id
            ? parseInt(params.id)
            : (currentUser ? currentUser.studentId : null);

        if (!profileId) {
            window.location.hash = '#explore';
            return '';
        }

        let profile = await App.getStudentProfile(profileId);

        if (!profile && currentUser && currentUser.studentId === profileId) {
            profile = currentUser;
        }

        if (!profile) {
            return `
                <div class="py-12 bg-slate-50 min-h-screen flex items-center justify-center">
                    <div class="card p-8 text-center max-w-md mx-auto space-y-4">
                        <h2 class="text-2xl font-bold text-slate-900">Student Profile Not Found</h2>
                        <p class="text-sm text-slate-500">The student account does not exist.</p>
                        <a href="#explore" class="btn btn-primary">Explore Peers</a>
                    </div>
                </div>
            `;
        }

        const feedbackList = (await App.getTeacherFeedback(profileId)) || [];
        const isSelf = currentUser && currentUser.studentId === profileId;

        const teachSkills = profile.teachSkills || [];
        const learnSkills = profile.learnSkills || [];
        const availabilitySlots = profile.availabilitySlots || [];

        return `
            <div class="py-10 bg-slate-50 min-h-screen">
                <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-8">

                    <div class="bg-white rounded-2xl p-8 border border-slate-200 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-6">

                        <div class="flex items-start gap-6">

                            <div class="text-center">
                                <img id="profile-avatar"
                                     src="${profile.avatarUrl || ''}"
                                     class="w-24 h-24 rounded-full object-cover border-4 border-indigo-100 shadow-md">

                                ${isSelf ? `
                                    <label for="profile-picture-input"
                                           class="inline-block mt-3 text-xs font-bold text-indigo-600 cursor-pointer hover:text-indigo-800">
                                        <i class="fa-solid fa-camera"></i> Change Photo
                                    </label>
                                    <input type="file"
                                           id="profile-picture-input"
                                           accept="image/png,image/jpeg,image/webp"
                                           class="hidden"
                                           onchange="ProfilePage.uploadProfilePicture(event)">
                                ` : ''}
                            </div>

                            <div class="space-y-1">
                                <div class="flex items-center gap-3">
                                    <h1 class="text-2xl font-extrabold text-slate-900">${profile.fullName}</h1>
                                    ${profile.averageRating > 0 ? `
                                        <span class="text-xs font-bold text-amber-600">
                                            <i class="fa-solid fa-star"></i>
                                            ${profile.averageRating} (${profile.totalReviews} reviews)
                                        </span>
                                    ` : ''}
                                </div>

                                <p class="text-sm font-semibold text-indigo-600">
                                    ${profile.department} • ${profile.academicYear}
                                </p>

                                <p class="text-xs text-slate-500">
                                    Student Reg No: ${profile.registrationNumber}
                                </p>

                                <p class="text-sm text-slate-600 pt-2 leading-relaxed max-w-2xl">
                                    ${profile.bio || 'No biography added yet.'}
                                </p>
                            </div>
                        </div>

                        <div>
                            ${isSelf ? `
                                <button onclick="ProfilePage.openEditModal()" class="btn btn-secondary">
                                    <i class="fa-solid fa-user-pen"></i> Edit Profile & Skills
                                </button>
                            ` : `
                                <button onclick="App.openRequestSessionModal(${profile.studentId})"
                                        class="btn btn-primary btn-lg">
                                    <i class="fa-solid fa-calendar-plus"></i>
                                    Request Learning Session
                                </button>
                            `}
                        </div>
                    </div>

                    <div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
                        <div class="lg:col-span-2 space-y-6">

                            <div class="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
                                <h2 class="text-lg font-bold border-b pb-3">Skills Can Teach</h2>
                                ${teachSkills.length ? teachSkills.map(sk => `
                                    <div class="p-4 rounded-xl bg-slate-50 border">
                                        <h4 class="font-bold text-sm">${sk.skillName}</h4>
                                        <p class="text-xs">${sk.proficiencyLevel}</p>
                                        <p class="text-xs">${sk.description || ''}</p>
                                    </div>
                                `).join('') : '<p class="text-xs text-slate-400">No teaching skills listed.</p>'}
                            </div>

                            <div class="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
                                <h2 class="text-lg font-bold border-b pb-3">Skills Want to Learn</h2>
                                ${learnSkills.length ? learnSkills.map(sk => `
                                    <div class="p-4 rounded-xl bg-slate-50 border">
                                        <h4 class="font-bold text-sm">${sk.skillName}</h4>
                                        <p class="text-xs">${sk.description || ''}</p>
                                    </div>
                                `).join('') : '<p class="text-xs text-slate-400">No learning skills listed.</p>'}
                            </div>

                            <div class="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
                                <h2 class="text-lg font-bold border-b pb-3">Peer Feedback & Reviews</h2>
                                ${feedbackList.length ? feedbackList.map(fb => `
                                    <div class="p-4 rounded-xl bg-slate-50 border space-y-2">
                                        <strong class="text-xs">${fb.reviewerName || 'Student Learner'}</strong>
                                        <p class="text-xs text-amber-600">★ ${fb.rating}/5</p>
                                        <p class="text-xs">${fb.comment}</p>
                                        ${fb.outcomeSummary ? `<p class="text-xs text-emerald-700">Outcome: ${fb.outcomeSummary}</p>` : ''}
                                    </div>
                                `).join('') : '<p class="text-xs text-slate-400">No reviews submitted yet.</p>'}
                            </div>
                        </div>

                        <div class="space-y-6">
                            <div class="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
                                <h3 class="font-bold border-b pb-2">Session Availability</h3>
                                ${availabilitySlots.length ? `
                                    <ul class="space-y-2 text-xs">
                                        ${availabilitySlots.map(slot => `
                                            <li class="flex justify-between p-2 rounded-lg bg-slate-50">
                                                <span>${slot.dayOfWeek}</span>
                                                <span>${slot.startTime} - ${slot.endTime}</span>
                                            </li>
                                        `).join('')}
                                    </ul>
                                ` : '<p class="text-xs text-slate-400">No availability times set.</p>'}
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `;
    },

    async uploadProfilePicture(event) {
        const file = event.target.files[0];

        if (!file) return;

        if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
            Components.showToast('Choose a JPG, PNG or WebP image.', 'error');
            return;
        }

        if (file.size > 2 * 1024 * 1024) {
            Components.showToast('Image must be smaller than 2 MB.', 'error');
            return;
        }

        const reader = new FileReader();

        reader.onload = async () => {
            const user = Auth.getCurrentUser();
            const imageData = reader.result;

            document.getElementById('profile-avatar').src = imageData;

            try {
                const updated = await App.updateProfile(user.studentId, {
                    avatarUrl: imageData
                });

                Auth.setCurrentUser({ ...user, ...updated });

                Components.showToast('Profile picture updated!', 'success');
                App.navigate(window.location.hash);
            } catch (error) {
                Components.showToast('Could not save profile picture.', 'error');
            }
        };

        reader.readAsDataURL(file);
    },

    async openEditModal() {
        const user = Auth.getCurrentUser();
        const skills = await App.getSkills();

        Components.openModal(
            'Edit Student Profile',
            `
                <form id="edit-profile-form" class="space-y-4">
                    <div class="form-group">
                        <label class="form-label">Full Name</label>
                        <input type="text" id="edit-fullname"
                               value="${user.fullName}" class="form-input" required>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Biography / Short Summary</label>
                        <textarea id="edit-bio" rows="3"
                                  class="form-textarea">${user.bio || ''}</textarea>
                    </div>

                    <div class="grid grid-cols-2 gap-3">
                        <div class="form-group">
                            <label class="form-label">Department</label>
                            <input type="text" id="edit-dept"
                                   value="${user.department}" class="form-input" required>
                        </div>

                        <div class="form-group">
                            <label class="form-label">Academic Year</label>
                            <input type="text" id="edit-year"
                                   value="${user.academicYear}" class="form-input" required>
                        </div>
                    </div>
                </form>
            `,
            `
                <button onclick="Components.closeModal()" class="btn btn-secondary btn-sm">Cancel</button>
                <button onclick="ProfilePage.saveProfile()" class="btn btn-primary btn-sm">Save Changes</button>
            `
        );
    },

    async saveProfile() {
        const user = Auth.getCurrentUser();

        const fullName = document.getElementById('edit-fullname').value;
        const bio = document.getElementById('edit-bio').value;
        const department = document.getElementById('edit-dept').value;
        const academicYear = document.getElementById('edit-year').value;

        const updated = await App.updateProfile(user.studentId, {
            fullName,
            bio,
            department,
            academicYear
        });

        Auth.setCurrentUser({ ...user, ...updated });

        Components.closeModal();
        Components.showToast('Profile updated successfully!', 'success');
        App.navigate(window.location.hash);
    }
};
