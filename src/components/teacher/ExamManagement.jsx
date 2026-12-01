import React, { useState, useMemo } from 'react';
import { Plus, Pencil, Trash2, Users, AlertTriangle, CheckCircle2 } from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import Modal from '../common/Modal';
import { detectTimeSlotConflicts } from '../../utils/validationUtils';
import { examService } from '../../services/examService';

const TIME_SLOTS = [
  'Morning (9:00 AM - 12:00 PM)',
  'Afternoon (2:00 PM - 5:00 PM)',
];

export default function ExamManagement({ exams, setExams, students, addToast }) {
  const [formOpen, setFormOpen] = useState(false);
  const [editingExam, setEditingExam] = useState(null);
  const [assignModalExam, setAssignModalExam] = useState(null);
  const [selectedRollInput, setSelectedRollInput] = useState('');

  const [formData, setFormData] = useState({
    id: '',
    subject: '',
    date: 'Day 1',
    timeSlot: TIME_SLOTS[0],
    branch: 'CSE',
    studentCount: 220,
    status: 'Scheduled',
  });

  const conflicts = useMemo(
    () => detectTimeSlotConflicts(students, exams),
    [students, exams]
  );

  const openAddModal = () => {
    setEditingExam(null);
    setFormData({
      id: `EX-${String(exams.length + 1).padStart(2, '0')}`,
      subject: '',
      date: 'Day 2',
      timeSlot: TIME_SLOTS[1],
      branch: 'ME',
      studentCount: students.filter((s) => s.branch === 'ME').length,
      status: 'Scheduled',
    });
    setFormOpen(true);
  };

  const openEditModal = (exam) => {
    setEditingExam(exam);
    setFormData({
      id: exam.id,
      subject: exam.subject,
      date: exam.date,
      timeSlot: exam.timeSlot,
      branch: exam.branch,
      studentCount: exam.studentCount,
      status: exam.status,
    });
    setFormOpen(true);
  };

  const handleSaveExam = async (e) => {
    e.preventDefault();
    const shortTime = formData.timeSlot.includes('Morning') ? '9 AM' : '2 PM';

    if (editingExam) {
      const payload = { ...formData, shortTime };
      const res = await examService.updateExam(editingExam.id, payload);
      if (!res.ok && !res.isNetworkError && res.error) {
        addToast(res.error, 'error');
        return;
      }
      const updated = res.ok && res.data ? res.data : { ...editingExam, ...payload };
      setExams((prev) =>
        prev.map((ex) => (ex.id === editingExam.id ? updated : ex))
      );
      addToast(`Updated exam ${formData.subject}.`, 'success');
    } else {
      if (exams.some((ex) => ex.id === formData.id.trim())) {
        addToast(`Exam ID ${formData.id} already exists.`, 'error');
        return;
      }
      const newExam = { ...formData, id: formData.id.trim(), shortTime };
      const res = await examService.createExam(newExam);
      if (!res.ok && !res.isNetworkError && res.error) {
        addToast(res.error, 'error');
        return;
      }
      setExams((prev) => [...prev, res.ok && res.data ? res.data : newExam]);
      addToast(`Created exam ${newExam.subject}.`, 'success');
    }
    setFormOpen(false);
  };

  const handleDeleteExam = async (exam) => {
    const res = await examService.deleteExam(exam.id);
    if (!res.ok && !res.isNetworkError && res.error) {
      addToast(res.error, 'error');
      return;
    }
    setExams((prev) => prev.filter((ex) => ex.id !== exam.id));
    addToast(`Deleted exam ${exam.subject}.`, 'info');
  };

  const openAssignModal = (exam) => {
    setAssignModalExam(exam);
    const defaultRolls =
      exam.assignedRollNumbers ||
      students.filter((s) => s.branch === exam.branch).map((s) => s.rollNumber);
    setSelectedRollInput(defaultRolls.join(', '));
  };

  const handleSaveAssignment = async () => {
    if (!assignModalExam) return;
    const rolls = selectedRollInput
      .split(/[\s,]+/)
      .map((r) => r.trim())
      .filter(Boolean);
    const uniqueRolls = [...new Set(rolls)];

    const res = await examService.updateExam(assignModalExam.id, {
      ...assignModalExam,
      assignedRollNumbers: uniqueRolls,
      studentCount: uniqueRolls.length,
    });
    if (!res.ok && !res.isNetworkError && res.error) {
      addToast(res.error, 'error');
      return;
    }

    setExams((prev) =>
      prev.map((ex) =>
        ex.id === assignModalExam.id
          ? (res.ok && res.data
              ? res.data
              : {
                  ...ex,
                  assignedRollNumbers: uniqueRolls,
                  studentCount: uniqueRolls.length,
                })
          : ex
      )
    );
    addToast(`Assigned ${uniqueRolls.length} student(s) to ${assignModalExam.subject}.`, 'success');
    setAssignModalExam(null);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Exam Management</h1>
          <p className="page-subtitle">
            Schedule examinations, assign cohorts, and detect same-slot registration conflicts.
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openAddModal}>
          <Plus size={16} />
          Create Exam
        </button>
      </div>

      {conflicts.length > 0 ? (
        <div className="alert alert-error">
          <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
          <div>
            <strong>Duplicate Time-Slot Registration Detected ({conflicts.length}):</strong>{' '}
            {conflicts
              .slice(0, 3)
              .map((c) => `${c.rollNumber} (${c.subjects.join(' & ')})`)
              .join(', ')}
            . Resolve before running allocation.
          </div>
        </div>
      ) : (
        <div className="alert alert-success">
          <CheckCircle2 size={18} />
          <span>
            No duplicate exam registrations detected across any scheduled time slot.
          </span>
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <div>
            <h3 className="card-title">Examination Schedule</h3>
            <p className="card-subtitle">
              Day 1 Morning, Day 1 Afternoon, and Day 2 Morning cohorts
            </p>
          </div>
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Exam ID</th>
                <th>Subject</th>
                <th>Date</th>
                <th>Time Slot</th>
                <th>Branch</th>
                <th>Student Count</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {exams.map((exam) => (
                <tr key={exam.id}>
                  <td style={{ fontWeight: 600 }}>{exam.id}</td>
                  <td style={{ fontWeight: 600 }}>{exam.subject}</td>
                  <td>{exam.date}</td>
                  <td>{exam.timeSlot}</td>
                  <td>
                    <StatusBadge status={exam.branch} />
                  </td>
                  <td>
                    <strong>{exam.studentCount}</strong> students
                  </td>
                  <td>
                    <StatusBadge status={exam.status} />
                  </td>
                  <td>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <button
                        type="button"
                        className="btn btn-outline btn-sm"
                        onClick={() => openAssignModal(exam)}
                      >
                        <Users size={13} />
                        Assign Students
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline btn-sm"
                        onClick={() => openEditModal(exam)}
                      >
                        <Pencil size={13} />
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger-outline btn-sm"
                        onClick={() => handleDeleteExam(exam)}
                      >
                        <Trash2 size={13} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create / Edit Exam Modal */}
      <Modal
        isOpen={formOpen}
        onClose={() => setFormOpen(false)}
        title={editingExam ? 'Edit Exam' : 'Create New Exam'}
        footer={
          <>
            <button type="button" className="btn btn-outline" onClick={() => setFormOpen(false)}>
              Cancel
            </button>
            <button type="submit" form="exam-form" className="btn btn-primary">
              {editingExam ? 'Save Changes' : 'Create Exam'}
            </button>
          </>
        }
      >
        <form id="exam-form" onSubmit={handleSaveExam} className="form-grid">
          <div className="form-group">
            <label className="form-label">Exam ID</label>
            <input
              type="text"
              className="form-input"
              value={formData.id}
              onChange={(e) => setFormData({ ...formData, id: e.target.value })}
              disabled={Boolean(editingExam)}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Subject</label>
            <input
              type="text"
              className="form-input"
              value={formData.subject}
              onChange={(e) => setFormData({ ...formData, subject: e.target.value })}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Date</label>
            <input
              type="text"
              className="form-input"
              value={formData.date}
              onChange={(e) => setFormData({ ...formData, date: e.target.value })}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Time Slot</label>
            <select
              className="form-select"
              value={formData.timeSlot}
              onChange={(e) => setFormData({ ...formData, timeSlot: e.target.value })}
            >
              {TIME_SLOTS.map((slot) => (
                <option key={slot} value={slot}>
                  {slot}
                </option>
              ))}
            </select>
          </div>
          <div className="form-group">
            <label className="form-label">Branch</label>
            <select
              className="form-select"
              value={formData.branch}
              onChange={(e) => {
                const branch = e.target.value;
                setFormData({
                  ...formData,
                  branch,
                  studentCount: students.filter((s) => s.branch === branch).length,
                });
              }}
            >
              <option value="CSE">CSE</option>
              <option value="ECE">ECE</option>
              <option value="ME">ME</option>
              <option value="Civil">Civil</option>
            </select>
          </div>
          <div className="form-group">
            <label className="form-label">Student Count</label>
            <input
              type="number"
              min="1"
              className="form-input"
              value={formData.studentCount}
              onChange={(e) => setFormData({ ...formData, studentCount: Number(e.target.value) })}
              required
            />
          </div>
        </form>
      </Modal>

      {/* Assign Students Modal */}
      <Modal
        isOpen={Boolean(assignModalExam)}
        onClose={() => setAssignModalExam(null)}
        title={`Assign Students — ${assignModalExam?.subject || ''}`}
        footer={
          <>
            <button type="button" className="btn btn-outline" onClick={() => setAssignModalExam(null)}>
              Cancel
            </button>
            <button type="button" className="btn btn-primary" onClick={handleSaveAssignment}>
              Save Student Roster
            </button>
          </>
        }
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <p style={{ fontSize: 13, color: 'var(--color-text-secondary)' }}>
            Comma-separated roll numbers registered for <strong>{assignModalExam?.subject}</strong>{' '}
            ({assignModalExam?.date} • {assignModalExam?.timeSlot}). Adding a student registered in
            another exam in the same slot will trigger the conflict detector.
          </p>
          <textarea
            rows={7}
            className="form-textarea"
            value={selectedRollInput}
            onChange={(e) => setSelectedRollInput(e.target.value)}
          />
        </div>
      </Modal>
    </div>
  );
}
