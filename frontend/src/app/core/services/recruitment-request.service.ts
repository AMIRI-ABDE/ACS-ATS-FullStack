import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { RecruitmentRequestResponse, RecruitmentRequestDto, Page } from '../models/api.models';
import { RequestStatus } from '../models/enums';

@Injectable({ providedIn: 'root' })
export class RecruitmentRequestService {
  private readonly API = '/api/recruitment-requests';
  constructor(private http: HttpClient) {}

  findAll(page = 0) { return this.http.get<Page<RecruitmentRequestResponse>>(this.API, { params: { page: String(page), size: '20' } }); }
  findById(id: number) { return this.http.get<RecruitmentRequestResponse>(this.API + '/' + id); }
  create(req: RecruitmentRequestDto) { return this.http.post<RecruitmentRequestResponse>(this.API, req); }
  updateStatus(id: number, status: RequestStatus) { return this.http.patch<RecruitmentRequestResponse>(this.API + '/' + id + '/status', null, { params: { status } }); }
  publish(id: number) { return this.http.patch<RecruitmentRequestResponse>(this.API + '/' + id + '/publish', null); }
  findOverdue() { return this.http.get<RecruitmentRequestResponse[]>(this.API + '/overdue'); }
  update(id: number, req: RecruitmentRequestDto) {
  return this.http.put<RecruitmentRequestResponse>(this.API + '/' + id, req);
}
}
