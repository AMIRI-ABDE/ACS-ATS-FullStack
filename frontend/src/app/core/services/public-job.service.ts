import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RecruitmentRequestResponse, CvResponse, Page } from '../models/api.models';
@Injectable({ providedIn: 'root' })
export class PublicJobService {
  constructor(private http: HttpClient) {}
  listJobs(page = 0) { return this.http.get<Page<RecruitmentRequestResponse>>('/api/public/jobs', { params: { page: String(page), size: '20' } }); }
  getJob(id: number) { return this.http.get<RecruitmentRequestResponse>('/api/public/jobs/' + id); }
  apply(jobId: number, file: File, data: Record<string, string>) {
    const fd = new FormData(); fd.append('file', file);
    Object.entries(data).forEach(([k, v]) => { if (v) fd.append(k, v); });
    return this.http.post<CvResponse>('/api/public/jobs/' + jobId + '/apply', fd);
  }
}
