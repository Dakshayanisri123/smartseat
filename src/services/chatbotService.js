import api from './api';

/**
 * Sends a student chat prompt to POST /api/ai/chat.
 * Falls back cleanly to deterministic grounded responses using published demo allocations.
 */
export const chatbotService = {
  async askAssistant({ message, studentId, examId, student, publishedAllocations, rooms }) {
    try {
      const { data } = await api.post('/ai/chat', {
        message,
        studentId,
        examId,
      });
      return { ok: true, fromBackend: true, reply: data.reply };
    } catch (err) {
      const fallbackReply = buildGroundedFallbackReply({
        message,
        student,
        publishedAllocations,
        rooms,
      });
      return {
        ok: true,
        fromBackend: false,
        isNetworkError: Boolean(err.isNetworkError),
        reply: fallbackReply,
      };
    }
  },
};

function buildGroundedFallbackReply({ message, student, publishedAllocations, rooms }) {
  const q = String(message || '').toLowerCase().trim();
  const studentAllocations = (publishedAllocations || []).filter(
    (a) => a.rollNumber === student?.rollNumber
  );

  if (q.includes('change') && q.includes('seat')) {
    return 'Students cannot change assigned seats directly. Seat assignments are locked after validation by the Examination Cell. If you have a documented medical or academic accommodation request, please contact the Exam Cell office.';
  }

  if (q.includes('broken') || q.includes('damaged') || q.includes('defect')) {
    return 'If your assigned seat is broken or unusable, notify the room invigilator immediately before the exam begins. The Exam Cell can mark the seat as Broken and reassign you to an available buffer seat.';
  }

  if (studentAllocations.length === 0) {
    return 'Your seating arrangement has not been published yet. Please check back later or contact the Examination Cell.';
  }

  // Match specific exam if mentioned in the query
  const matchedBySubject = studentAllocations.find((a) =>
    q.includes(a.subject.toLowerCase())
  );
  const primary = matchedBySubject || studentAllocations[0];

  if (q.includes('hall a') || q.includes('find') || q.includes('where is hall')) {
    const roomInfo = (rooms || []).find(
      (r) =>
        q.includes(r.name.toLowerCase()) ||
        r.name.toLowerCase() === primary.roomName.toLowerCase()
    );
    if (roomInfo) {
      return `${roomInfo.name} is located at ${roomInfo.building}. Your ${primary.subject} exam is in ${primary.roomName}, Row ${primary.row}, Seat ${primary.seatId}.`;
    }
  }

  if (q.includes('seat') || q.includes('row') || q.includes('number')) {
    const summary = studentAllocations
      .map(
        (a) =>
          `• ${a.subject} (${a.date}, ${a.time}): ${a.roomName}, Row ${a.row}, Col ${a.col} — Seat ${a.seatId}`
      )
      .join('\n');
    return `Here are your published seat assignments:\n${summary}`;
  }

  if (q.includes('time') || q.includes('when') || q.includes('schedule')) {
    const summary = studentAllocations
      .map((a) => `• ${a.subject}: ${a.date} at ${a.time} (${a.roomName}, Seat ${a.seatId})`)
      .join('\n');
    return `Your upcoming published exam timings:\n${summary}`;
  }

  if (q.includes('room') || q.includes('hall') || q.includes('where')) {
    return `Your ${primary.subject} exam is in ${primary.roomName}, Row ${primary.row}, Seat ${primary.seatId} (${primary.date} at ${primary.time}).`;
  }

  return `Hello ${student?.name || 'Student'}! For ${primary.subject} (${primary.date}, ${primary.time}), you are assigned to ${primary.roomName}, Seat ${primary.seatId} (Row ${primary.row}, Col ${primary.col}). You have ${studentAllocations.length} published exam seat assignment(s).`;
}
