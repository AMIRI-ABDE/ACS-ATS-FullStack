import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { CvResponse, CvSimilarityResult, Page } from '../models/api.models';
import { CvProcessingStatus, SelectionStatus, Specialty } from '../models/enums';

@Injectable({ providedIn: 'root' })
export class CvService {
  private readonly API = '/api/cvs';
  constructor(private http: HttpClient) {}

  search(filters: Record<string, any> = {}) {
    let p = new HttpParams();
    Object.entries(filters).forEach(([k, v]) => { if (v !== undefined && v !== null && v !== '') p = p.set(k, String(v)); });
    if (!p.has('page')) p = p.set('page', '0');
    if (!p.has('size')) p = p.set('size', '20');
    return this.http.get<Page<CvResponse>>(this.API, { params: p });
  }

  searchSimilar(query: string, page = 0) {
    return this.http.get<Page<CvSimilarityResult>>(this.API + '/search/similar', { params: { query, page: String(page), size: '20' } });
  }

  findById(id: number) { return this.http.get<CvResponse>(this.API + '/' + id); }

  upload(file: File, department: string, extra: Record<string, string> = {}) {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('department', department);
    Object.entries(extra).forEach(([k, v]) => { if (v) fd.append(k, v); });
    return this.http.post<CvResponse>(this.API, fd);
  }

  flag(id: number, requestId: number) { return this.http.post<CvResponse>(this.API + '/' + id + '/flag', null, { params: { recruitmentRequestId: String(requestId) } }); }
  decide(id: number, status: SelectionStatus, motive?: string) { return this.http.patch<CvResponse>(this.API + '/' + id + '/decide', { status, motive }); }
  downloadUrl(id: number) { return this.API + '/' + id + '/download'; }
  download(id: number) {
  return this.http.get(this.API + '/' + id + '/download', { responseType: 'blob' });
  }
  getEmailTemplates() { return this.http.get<any[]>('/api/email-templates'); }
  previewEmail(templateId: number, vars: Record<string, string>) {
   return this.http.post<{subject: string; body: string}>('/api/email-templates/' + templateId + '/preview', vars);
  }
}
