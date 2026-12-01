import React, { useState, useMemo } from 'react';
import {
  Search,
  Plus,
  Upload,
  Pencil,
  Trash2,
  AlertCircle,
  CheckCircle2,
  Download,
} from 'lucide-react';
import * as XLSX from 'xlsx';
import StatusBadge from '../common/StatusBadge';
import Modal from '../common/Modal';
import { validateImportedStudents } from '../../utils/validationUtils';
import { studentService } from '../../services/studentService';

const PAGE_SIZE = 15;

export default function StudentManagement({
  students,
  setStudents,
  globalSearch,
  addToast,
}) {
  const [search, setSearch] = useState('');
  const [branchFilter, setBranchFilter] = useState('All');
  const [yearFilter, setYearFilter] = useState('All');
  const [page, setPage] = useState(1);

  const [formOpen, setFormOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState(null);
  const [formData, setFormData] = useState({
    rollNumber: '',
    name: '',
    branch: 'CSE',
    year: 3,
    examSubject: 'Data Structures',
  });

  const [importOpen, setImportOpen] = useState(false);
  const [importErrors, setImportErrors] = useState([]);
  const [importPreviewCount, setImportPreviewCount] = useState(0);

  const query = (search || globalSearch || '').toLowerCase().trim();

  const filtered = useMemo(() => {
    return students.filter((s) => {
      if (branchFilter !== 'All' && s.branch !== branchFilter) return false;
      if (yearFilter !== 'All' && String(s.year) !== yearFilter) return false;
      if (query) {
        const hay = `${s.rollNumber} ${s.name} ${s.branch} ${s.examSubject}`.toLowerCase();
        if (!hay.includes(query)) return false;
      }
      return true;
    });
  }, [students, branchFilter, yearFilter, query]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const safePage = Math.min(page, totalPages);
  const pagedStudents = filtered.slice((safePage - 1) * PAGE_SIZE, safePage * PAGE_SIZE);

  const openAddModal = () => {
    setEditingStudent(null);
    setFormData({
      rollNumber: '',
      name: '',
      branch: 'CSE',
      year: 3,
      examSubject: 'Data Structures',
    });
    setFormOpen(true);
  };

  const openEditModal = (student) => {
    setEditingStudent(student);
    setFormData({
      rollNumber: student.rollNumber,
      name: student.name,
      branch: student.branch,
      year: student.year,
      examSubject: student.examSubject,
    });
    setFormOpen(true);
  };

  const handleSaveStudent = async (e) => {
    e.preventDefault();
    const roll = formData.rollNumber.trim();
    const name = formData.name.trim();
    if (!roll || !name) return;

    if (!editingStudent && students.some((s) => s.rollNumber === roll)) {
      addToast(`Roll number ${roll} already exists.`, 'error');
      return;
    }

    if (editingStudent) {
      const res = await studentService.updateStudent(editingStudent.id, {
        ...formData,
        rollNumber: roll,
        name,
        year: Number(formData.year),
      });
      if (!res.ok && !res.isNetworkError && res.error) {
        addToast(res.error, 'error');
        return;
      }
      const updated = res.ok && res.data ? res.data : { ...editingStudent, ...formData, rollNumber: roll, name };
      setStudents((prev) =>
        prev.map((s) => (s.id === editingStudent.id ? updated : s))
      );
      addToast(`Updated student ${name} (${roll}).`, 'success');
    } else {
      const newStudent = {
        id: `stu-${roll}`,
        ...formData,
        rollNumber: roll,
        name,
        year: Number(formData.year),
      };
      const res = await studentService.createStudent(newStudent);
      if (!res.ok && !res.isNetworkError && res.error) {
        addToast(res.error, 'error');
        return;
      }
      setStudents((prev) => [res.ok && res.data ? res.data : newStudent, ...prev]);
      addToast(`Added student ${name} (${roll}).`, 'success');
    }
    setFormOpen(false);
  };

  const handleDeleteStudent = async (student) => {
    const res = await studentService.deleteStudent(student.id);
    if (!res.ok && !res.isNetworkError && res.error) {
      addToast(res.error, 'error');
      return;
    }
    setStudents((prev) => prev.filter((s) => s.id !== student.id));
    addToast(`Removed ${student.name} (${student.rollNumber}).`, 'info');
  };

  const handleFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setImportErrors([]);
    setImportPreviewCount(0);

    try {
      const buffer = await file.arrayBuffer();
      const workbook = XLSX.read(buffer, { type: 'array' });
      const firstSheet = workbook.Sheets[workbook.SheetNames[0]];
      const rows = XLSX.utils.sheet_to_json(firstSheet, { defval: '' });

      if (rows.length === 0) {
        setImportErrors(['The uploaded file contains no data rows.']);
        return;
      }

      const { validRows, errors } = validateImportedStudents(rows, students);
      setImportErrors(errors);
      setImportPreviewCount(validRows.length);

      if (validRows.length > 0) {
        const res = await studentService.importStudents(validRows);
        if (res.ok && res.data?.students) {
          setStudents((prev) => [...res.data.students, ...prev]);
          if (res.data.errors?.length) {
            setImportErrors((prev) => [...prev, ...res.data.errors]);
          }
          addToast(`Imported ${res.data.importedCount} student(s) to backend.`, 'success');
        } else {
          setStudents((prev) => [...validRows, ...prev]);
          addToast(`Imported ${validRows.length} student(s) successfully.`, 'success');
        }
      }
    } catch {
      setImportErrors(['Unable to parse file. Upload a valid .csv, .xlsx, or .xls file.']);
    }
    e.target.value = '';
  };

  const downloadSampleTemplate = () => {
    const csv =
      'Roll Number,Name,Branch,Year,Exam Subject\n2400080991,Ananya Verma,CSE,3,Data Structures\n2400090992,Rohan Iyer,ECE,3,Signals\n';
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'smartseat_students_template.csv';
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Student Management</h1>
          <p className="page-subtitle">
            Manage {students.length} registered students, filter cohorts, or import CSV/Excel rosters.
          </p>
        </div>
        <div className="toolbar-group">
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => {
              setImportErrors([]);
              setImportPreviewCount(0);
              setImportOpen(true);
            }}
          >
            <Upload size={16} />
            Import CSV / Excel
          </button>
          <button type="button" className="btn btn-primary" onClick={openAddModal}>
            <Plus size={16} />
            Add Student
          </button>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div className="toolbar" style={{ width: '100%' }}>
            <div className="search-input-wrap" style={{ flex: 1, maxWidth: 320 }}>
              <Search size={15} />
              <input
                type="text"
                className="form-input"
                placeholder="Search by roll number or name..."
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(1);
                }}
              />
            </div>

            <div className="toolbar-group">
              <select
                className="form-select"
                style={{ width: 150 }}
                value={branchFilter}
                onChange={(e) => {
                  setBranchFilter(e.target.value);
                  setPage(1);
                }}
                aria-label="Filter by branch"
              >
                <option value="All">All Branches</option>
                <option value="CSE">CSE</option>
                <option value="ECE">ECE</option>
                <option value="ME">ME</option>
                <option value="Civil">Civil</option>
              </select>

              <select
                className="form-select"
                style={{ width: 140 }}
                value={yearFilter}
                onChange={(e) => {
                  setYearFilter(e.target.value);
                  setPage(1);
                }}
                aria-label="Filter by year"
              >
                <option value="All">All Years</option>
                <option value="1">Year 1</option>
                <option value="2">Year 2</option>
                <option value="3">Year 3</option>
                <option value="4">Year 4</option>
              </select>
            </div>
          </div>
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Roll Number</th>
                <th>Name</th>
                <th>Branch</th>
                <th>Year</th>
                <th>Exam Subject</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {pagedStudents.length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', padding: 28, color: 'var(--color-text-muted)' }}>
                    No students match your filters.
                  </td>
                </tr>
              ) : (
                pagedStudents.map((stu) => (
                  <tr key={stu.id}>
                    <td style={{ fontWeight: 600 }}>{stu.rollNumber}</td>
                    <td>{stu.name}</td>
                    <td>
                      <StatusBadge status={stu.branch} />
                    </td>
                    <td>Year {stu.year}</td>
                    <td>{stu.examSubject}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => openEditModal(stu)}
                          aria-label={`Edit ${stu.name}`}
                        >
                          <Pencil size={13} />
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-sm"
                          onClick={() => handleDeleteStudent(stu)}
                          aria-label={`Delete ${stu.name}`}
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div
          style={{
            padding: '12px 20px',
            borderTop: '1px solid var(--color-border)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: 10,
          }}
        >
          <span style={{ fontSize: 13, color: 'var(--color-text-secondary)' }}>
            Showing {filtered.length === 0 ? 0 : (safePage - 1) * PAGE_SIZE + 1}–
            {Math.min(safePage * PAGE_SIZE, filtered.length)} of {filtered.length} students
          </span>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <button
              type="button"
              className="btn btn-outline btn-sm"
              disabled={safePage <= 1}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
            >
              Previous
            </button>
            <span style={{ fontSize: 13, fontWeight: 500 }}>
              Page {safePage} of {totalPages}
            </span>
            <button
              type="button"
              className="btn btn-outline btn-sm"
              disabled={safePage >= totalPages}
              onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
            >
              Next
            </button>
          </div>
        </div>
      </div>

      {/* Add / Edit Student Modal */}
      <Modal
        isOpen={formOpen}
        onClose={() => setFormOpen(false)}
        title={editingStudent ? 'Edit Student Record' : 'Add New Student'}
        footer={
          <>
            <button type="button" className="btn btn-outline" onClick={() => setFormOpen(false)}>
              Cancel
            </button>
            <button type="submit" form="student-form" className="btn btn-primary">
              {editingStudent ? 'Save Changes' : 'Add Student'}
            </button>
          </>
        }
      >
        <form id="student-form" onSubmit={handleSaveStudent} className="form-grid">
          <div className="form-group">
            <label className="form-label">Roll Number</label>
            <input
              type="text"
              className="form-input"
              value={formData.rollNumber}
              onChange={(e) => setFormData({ ...formData, rollNumber: e.target.value })}
              disabled={Boolean(editingStudent)}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Full Name</label>
            <input
              type="text"
              className="form-input"
              value={formData.name}
              onChange={(e) => setFormData({ ...formData, name: e.target.value })}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Branch</label>
            <select
              className="form-select"
              value={formData.branch}
              onChange={(e) => setFormData({ ...formData, branch: e.target.value })}
            >
              <option value="CSE">CSE</option>
              <option value="ECE">ECE</option>
              <option value="ME">ME</option>
              <option value="Civil">Civil</option>
            </select>
          </div>
          <div className="form-group">
            <label className="form-label">Year</label>
            <select
              className="form-select"
              value={formData.year}
              onChange={(e) => setFormData({ ...formData, year: Number(e.target.value) })}
            >
              <option value={1}>Year 1</option>
              <option value={2}>Year 2</option>
              <option value={3}>Year 3</option>
              <option value={4}>Year 4</option>
            </select>
          </div>
          <div className="form-group" style={{ gridColumn: '1 / -1' }}>
            <label className="form-label">Primary Exam Subject</label>
            <input
              type="text"
              className="form-input"
              value={formData.examSubject}
              onChange={(e) => setFormData({ ...formData, examSubject: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* CSV / Excel Import Modal */}
      <Modal
        isOpen={importOpen}
        onClose={() => setImportOpen(false)}
        title="Import Students (CSV / Excel)"
        footer={
          <button type="button" className="btn btn-primary" onClick={() => setImportOpen(false)}>
            Done
          </button>
        }
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <p style={{ fontSize: 13.5, color: 'var(--color-text-secondary)' }}>
            Upload a <code>.csv</code>, <code>.xlsx</code>, or <code>.xls</code> file with
            columns: <strong>Roll Number, Name, Branch, Year, Exam Subject</strong>. Duplicate
            roll numbers and invalid branches are automatically flagged.
          </p>

          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            <label className="btn btn-secondary" style={{ cursor: 'pointer' }}>
              <Upload size={15} />
              Choose File
              <input
                type="file"
                accept=".csv,.xlsx,.xls"
                onChange={handleFileUpload}
                style={{ display: 'none' }}
              />
            </label>
            <button type="button" className="btn btn-outline" onClick={downloadSampleTemplate}>
              <Download size={15} />
              Download Sample CSV
            </button>
          </div>

          {importPreviewCount > 0 && (
            <div className="alert alert-success">
              <CheckCircle2 size={17} />
              <span>Validated and added {importPreviewCount} student record(s).</span>
            </div>
          )}

          {importErrors.length > 0 && (
            <div className="alert alert-error" style={{ flexDirection: 'column', gap: 6 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 600 }}>
                <AlertCircle size={16} />
                Validation Errors ({importErrors.length})
              </div>
              <ul style={{ margin: 0, paddingLeft: 18, fontSize: 12.5 }}>
                {importErrors.slice(0, 8).map((err, i) => (
                  <li key={i}>{err}</li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </Modal>
    </div>
  );
}
