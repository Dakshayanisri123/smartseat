import React from 'react';
import { Download, CheckCircle2 } from 'lucide-react';
import StatusBadge from '../common/StatusBadge';
import { downloadSeatingCSV } from '../../utils/exportUtils';
import { getRoomAvailableSeatCount } from '../../utils/allocationUtils';

export default function ReportsPage({ exams, rooms, allocationsBySlot }) {
  const slotList = Object.values(allocationsBySlot);

  const exportFullSlotCSV = (slot) => {
    downloadSeatingCSV({
      filename: `SmartSeat_${slot.date.replace(/\s+/g, '_')}_Full_Report.csv`,
      assignments: slot.assignments,
    });
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Examination Reports &amp; Audits</h1>
          <p className="page-subtitle">
            Download complete slot-wise seating rosters and inspect room capacity metrics.
          </p>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Slot Allocation Summary</h3>
        </div>
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Date</th>
                <th>Time Slot</th>
                <th>Strategy</th>
                <th>Allocated</th>
                <th>Unallocated</th>
                <th>Status</th>
                <th>Export</th>
              </tr>
            </thead>
            <tbody>
              {slotList.map((slot) => (
                <tr key={slot.slotKey}>
                  <td style={{ fontWeight: 600 }}>{slot.date}</td>
                  <td>{slot.timeSlot}</td>
                  <td>{slot.strategy}</td>
                  <td>{slot.assignments.length}</td>
                  <td>{slot.unallocatedStudents?.length || 0}</td>
                  <td>
                    <StatusBadge status={slot.status} />
                  </td>
                  <td>
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      disabled={slot.assignments.length === 0}
                      onClick={() => exportFullSlotCSV(slot)}
                    >
                      <Download size={14} />
                      Export CSV
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Room Capacity Audit</h3>
        </div>
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Room</th>
                <th>Location</th>
                <th>Physical Seats</th>
                <th>Usable Seats</th>
                <th>Broken / Blocked</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {rooms.map((r) => (
                <tr key={r.id}>
                  <td style={{ fontWeight: 600 }}>{r.name}</td>
                  <td>{r.building}</td>
                  <td>{r.rows * r.cols}</td>
                  <td>{getRoomAvailableSeatCount(r)}</td>
                  <td>
                    {(r.brokenSeats || []).length} / {(r.blockedSeats || []).length}
                  </td>
                  <td>
                    <StatusBadge status={r.status} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="alert alert-success">
        <CheckCircle2 size={18} />
        <span>
          {exams.filter((e) => e.status === 'Published').length} of {exams.length} scheduled
          examinations have published, constraint-verified seating charts.
        </span>
      </div>
    </div>
  );
}
